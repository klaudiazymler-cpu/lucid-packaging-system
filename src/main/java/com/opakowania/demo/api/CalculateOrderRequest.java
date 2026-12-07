package com.opakowania.demo.api;

import java.util.List;

public record CalculateOrderRequest(
        List<OrderItemRequest> items
) {
    public record OrderItemRequest(
            Long componentId,
            int quantity
    ) {}
}