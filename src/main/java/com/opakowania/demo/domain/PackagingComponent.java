package com.opakowania.demo.domain;

import io.vavr.control.Either;
import java.util.Objects;

public record PackagingComponent(
        String name,
        MaterialType materialType,
        double weightInGrams
) {
    public PackagingComponent {
        Objects.requireNonNull(name, "Nazwa komponentu nie może być null.");
        Objects.requireNonNull(materialType, "Typ materiału nie może być null.");
        if (name.isBlank()) {
            throw new IllegalArgumentException("Nazwa komponentu nie może być pusta.");
        }
        if (weightInGrams <= 0) {
            throw new IllegalArgumentException("Masa komponentu musi być większa od zera.");
        }
    }

    public static Either<String, PackagingComponent> create(String name, MaterialType materialType, double weightInGrams) {
        if (name == null || name.isBlank()) {
            return Either.left("Nazwa komponentu nie może być pusta.");
        }
        if (materialType == null) {
            return Either.left("Typ materiału nie może być null.");
        }
        if (weightInGrams <= 0) {
            return Either.left("Masa komponentu musi być większa od zera.");
        }
        return Either.right(new PackagingComponent(name.trim(), materialType, weightInGrams));
    }
}
