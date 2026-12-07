package com.opakowania.demo.api;

public record AssignComponentRequest(
        String productIdentifier,
        Long componentId,
        int quantity
) {}