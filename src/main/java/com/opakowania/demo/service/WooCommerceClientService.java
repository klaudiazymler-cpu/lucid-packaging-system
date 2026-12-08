package com.opakowania.demo.service;

import com.opakowania.demo.api.CalculateProductsRequest.ProductItem;
import com.opakowania.demo.api.WooCommerceOrder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Optional;

@Service
public class WooCommerceClientService {

    private final WebClient webClient;
    private final String authHeader;

    public WooCommerceClientService(
            @Value("${woocommerce.url:}") String baseUrl,
            @Value("${woocommerce.consumer-key:}") String consumerKey,
            @Value("${woocommerce.consumer-secret:}") String consumerSecret
    ) {
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl)
                .build();
        String credentials = consumerKey + ":" + consumerSecret;
        this.authHeader = "Basic " + Base64.getEncoder()
                .encodeToString(credentials.getBytes(StandardCharsets.UTF_8));
    }

    public Flux<WooCommerceOrder> fetchCompletedOrders(String afterIsoDate, String beforeIsoDate) {
        return webClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/wp-json/wc/v3/orders")
                        .queryParam("status", "completed")
                        .queryParam("per_page", 100)
                        .queryParamIfPresent("after", Optional.ofNullable(afterIsoDate).filter(s -> !s.isBlank()))
                        .queryParamIfPresent("before", Optional.ofNullable(beforeIsoDate).filter(s -> !s.isBlank()))
                        .build())
                .header("Authorization", authHeader)
                .retrieve()
                .bodyToFlux(WooCommerceOrder.class);
    }

    public Flux<ProductItem> fetchCompletedOrderItems(String afterIsoDate, String beforeIsoDate) {
        return fetchCompletedOrders(afterIsoDate, beforeIsoDate)
                .flatMapIterable(order -> order.lineItems() == null ? java.util.List.of() : order.lineItems())
                .filter(item -> item.sku() != null && !item.sku().isBlank() && item.quantity() > 0)
                .map(item -> new ProductItem(item.sku().trim(), item.quantity()));
    }
}
