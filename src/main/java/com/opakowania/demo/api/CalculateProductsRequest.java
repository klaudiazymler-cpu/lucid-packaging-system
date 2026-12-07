package com.opakowania.demo.api;

import java.util.List;

public record CalculateProductsRequest(
        List<ProductItem> items
) {
    public record ProductItem(
            String productIdentifier,
            int quantity
    ) {}
}
