package com.opakowania.demo.domain;

import io.vavr.control.Either;
import java.util.List;
import java.util.Objects;

public record OrderItem(
        String productId,
        int quantity,
        List<PackagingComponent> packagingComponents
) {
    public OrderItem {
        Objects.requireNonNull(productId, "Identyfikator produktu nie może być null.");
        Objects.requireNonNull(packagingComponents, "Lista komponentów nie może być null.");
        if (productId.isBlank()) {
            throw new IllegalArgumentException("Identyfikator produktu nie może być pusty.");
        }
        if (quantity <= 0) {
            throw new IllegalArgumentException("Ilość sztuk musi być większa od zera.");
        }
        packagingComponents = List.copyOf(packagingComponents);
    }

    public static Either<String, OrderItem> create(String productId, int quantity, List<PackagingComponent> packagingComponents) {
        if (productId == null || productId.isBlank()) {
            return Either.left("Identyfikator produktu nie może być pusty.");
        }
        if (quantity <= 0) {
            return Either.left("Ilość sztuk musi być większa od zera.");
        }
        if (packagingComponents == null) {
            return Either.left("Lista komponentów nie może być null.");
        }
        return Either.right(new OrderItem(productId.trim(), quantity, packagingComponents));
    }
}
