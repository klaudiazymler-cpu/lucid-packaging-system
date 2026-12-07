package com.opakowania.demo.api;

import java.util.List;

public record AssignBatchRequest(
        String productIdentifier,
        List<ComponentQuantity> components
) {
    public record ComponentQuantity(
            Long componentId,
            int quantity
    ) {}
}