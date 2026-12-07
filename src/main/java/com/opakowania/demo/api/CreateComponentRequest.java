package com.opakowania.demo.api;

public record CreateComponentRequest(
        String name,
        String materialType,
        double weightInGrams
) {}