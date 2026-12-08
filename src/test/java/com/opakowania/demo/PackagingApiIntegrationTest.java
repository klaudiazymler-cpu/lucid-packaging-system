package com.opakowania.demo;

import com.opakowania.demo.api.AssignBatchRequest;
import com.opakowania.demo.api.AssignComponentRequest;
import com.opakowania.demo.api.CalculateOrderRequest;
import com.opakowania.demo.api.CalculateProductsRequest;
import com.opakowania.demo.api.CreateComponentRequest;
import com.opakowania.demo.repository.PackagingComponentEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient;
import org.springframework.http.MediaType;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "spring.r2dbc.url=r2dbc:h2:mem:///testdb;DB_CLOSE_DELAY=-1")
@AutoConfigureWebTestClient
class PackagingApiIntegrationTest {

    @Autowired
    private WebTestClient webTestClient;

    @Test
    void shouldExecuteFullPackagingWorkflowAndGeneratePdfReport() {
        String uniqueSingleSku = "SKU-SINGLE-" + UUID.randomUUID();
        String uniqueBatchSku = "SKU-BATCH-" + UUID.randomUUID();

        CreateComponentRequest paperBox = new CreateComponentRequest("Karton Testowy", "PAPIER", 115.0);
        PackagingComponentEntity savedPaper = webTestClient.post()
                .uri("/api/packaging/components")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(paperBox)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(PackagingComponentEntity.class)
                .returnResult()
                .getResponseBody();

        assertThat(savedPaper).isNotNull();

        CreateComponentRequest plasticBag = new CreateComponentRequest("Woreczek Strunowy", "PLASTIK", 12.5);
        PackagingComponentEntity savedPlastic = webTestClient.post()
                .uri("/api/packaging/components")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(plasticBag)
                .exchange()
                .expectStatus().isCreated()
                .expectBody(PackagingComponentEntity.class)
                .returnResult()
                .getResponseBody();

        assertThat(savedPlastic).isNotNull();

        webTestClient.get()
                .uri("/api/packaging/components")
                .exchange()
                .expectStatus().isOk();

        webTestClient.get()
                .uri("/api/packaging/components/" + savedPaper.id())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Karton Testowy");

        webTestClient.get()
                .uri("/api/packaging/components/999999")
                .exchange()
                .expectStatus().isNotFound();

        webTestClient.post()
                .uri("/api/packaging/products/assign")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new AssignComponentRequest(uniqueSingleSku, savedPaper.id(), 1))
                .exchange()
                .expectStatus().isCreated();

        webTestClient.post()
                .uri("/api/packaging/products/assign-batch")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new AssignBatchRequest(
                        uniqueBatchSku,
                        List.of(
                                new AssignBatchRequest.ComponentQuantity(savedPaper.id(), 1),
                                new AssignBatchRequest.ComponentQuantity(savedPlastic.id(), 2)
                        )
                ))
                .exchange()
                .expectStatus().isOk();

        webTestClient.post()
                .uri("/api/packaging/calculate")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CalculateOrderRequest(List.of(
                        new CalculateOrderRequest.OrderItemRequest(savedPaper.id(), 2),
                        new CalculateOrderRequest.OrderItemRequest(savedPlastic.id(), 4)
                )))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalWeightInGrams").isEqualTo(280.0);

        CalculateProductsRequest productsRequest = new CalculateProductsRequest(List.of(
                new CalculateProductsRequest.ProductItem(uniqueBatchSku, 2)
        ));

        webTestClient.post()
                .uri("/api/packaging/calculate-by-products")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(productsRequest)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalWeightInGrams").isEqualTo(369.0);

        byte[] pdfBytes = webTestClient.post()
                .uri("/api/packaging/report/pdf")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(productsRequest)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentType(MediaType.APPLICATION_PDF)
                .expectBody(byte[].class)
                .returnResult()
                .getResponseBody();

        assertThat(pdfBytes).isNotNull();
        assertThat(pdfBytes.length).isGreaterThan(500);
    }

    @Test
    void shouldReturnBadRequestForInvalidInputs() {
        webTestClient.post()
                .uri("/api/packaging/components")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CreateComponentRequest("", "NIEZNANY", -10.0))
                .exchange()
                .expectStatus().isBadRequest();

        webTestClient.post()
                .uri("/api/packaging/calculate")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CalculateOrderRequest(List.of()))
                .exchange()
                .expectStatus().isBadRequest();

        webTestClient.post()
                .uri("/api/packaging/calculate-by-products")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CalculateProductsRequest(List.of()))
                .exchange()
                .expectStatus().isBadRequest();

        webTestClient.post()
                .uri("/api/packaging/report/pdf")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(new CalculateProductsRequest(List.of()))
                .exchange()
                .expectStatus().isBadRequest();
    }
}
