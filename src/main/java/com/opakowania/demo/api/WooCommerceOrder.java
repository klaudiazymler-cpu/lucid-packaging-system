package com.opakowania.demo.api;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;

@JsonIgnoreProperties(ignoreUnknown = true)
public record WooCommerceOrder(
        Long id,
        String status,
        @JsonProperty("line_items") List<LineItem> lineItems
) {
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record LineItem(
            Long id,
            String name,
            String sku,
            Integer quantity
    ) {}
}