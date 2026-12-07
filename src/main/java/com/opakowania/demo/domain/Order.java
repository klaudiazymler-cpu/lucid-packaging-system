package com.opakowania.demo.domain;

import io.vavr.control.Either;
import java.time.Instant;
import java.util.List;
import java.util.Objects;

public record Order(
        String orderId,
        Instant orderDate,
        List<OrderItem> items
) {
    public Order {
        Objects.requireNonNull(orderId, "Identyfikator zamówienia nie może być null.");
        Objects.requireNonNull(orderDate, "Data zamówienia nie może być null.");
        Objects.requireNonNull(items, "Lista pozycji zamówienia nie może być null.");
        if (orderId.isBlank()) {
            throw new IllegalArgumentException("Identyfikator zamówienia nie może być pusty.");
        }
        items = List.copyOf(items);
    }

    public static Either<String, Order> create(String orderId, Instant orderDate, List<OrderItem> items) {
        if (orderId == null || orderId.isBlank()) {
            return Either.left("Identyfikator zamówienia nie może być pusty.");
        }
        if (orderDate == null) {
            return Either.left("Data zamówienia nie może być null.");
        }
        if (items == null) {
            return Either.left("Lista pozycji zamówienia nie może być null.");
        }
        return Either.right(new Order(orderId.trim(), orderDate, items));
    }
}
