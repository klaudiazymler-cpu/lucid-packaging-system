package com.opakowania.demo.repository;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("PRODUCT_PACKAGING")
public record ProductPackagingEntity(
        @Id Long id,
        String productIdentifier,
        Long componentId,
        int quantity
) {}