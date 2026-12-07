package com.opakowania.demo.repository;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("PACKAGING_COMPONENTS")
public record PackagingComponentEntity(
        @Id Long id,
        String name,
        String materialType,
        double weightInGrams
) {}
