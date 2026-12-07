package com.opakowania.demo.service;

import com.opakowania.demo.api.CalculateProductsRequest.ProductItem;
import com.opakowania.demo.api.WooCommerceOrder;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Flux;

@Service
public class WooCommerceClientService {

    private final WebClient webClient;

    public WooCommerceClientService(
            @Value("${woocommerce.url}") String baseUrl,
            @Value("${woocommerce.consumer-key}") String consumerKey,
            @Value("${woocommerce.consumer-secret}") String consumerSecret
    ) {
        this.webClient = WebClient.builder()
                .baseUrl(baseUrl.replaceAll("/+$", ""))
                .defaultHeaders(headers -> headers.setBasicAuth(consumerKey, consumerSecret))
                .build();
    }

    public Flux<ProductItem> fetchCompletedOrderItems(String afterIsoDate, String beforeIsoDate) {
        return webClient.get()
                .uri(uriBuilder -> {
                    uriBuilder.path("/wp-json/wc/v3/orders")
                            .queryParam("status", "completed")
                            .queryParam("per_page", 100);
                    if (afterIsoDate != null && !afterIsoDate.isBlank()) {
                        uriBuilder.queryParam("after", afterIsoDate);
                    }
                    if (beforeIsoDate != null && !beforeIsoDate.isBlank()) {
                        uriBuilder.queryParam("before", beforeIsoDate);
                    }
                    return uriBuilder.build();
                })
                .retrieve()
                .bodyToFlux(WooCommerceOrder.class)
                .flatMapIterable(order -> {
                    if (order.lineItems() == null) {
                        return java.util.List.of();
                    }
                    return order.lineItems().stream()
                            .map(item -> {
                                String identifier = (item.sku() != null && !item.sku().isBlank())
                                        ? item.sku()
                                        : item.name();
                                return new ProductItem(identifier, item.quantity());
                            })
                            .toList();
                });
    }
}