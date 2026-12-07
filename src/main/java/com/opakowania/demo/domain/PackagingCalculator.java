package com.opakowania.demo.domain;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class PackagingCalculator {

    private PackagingCalculator() {}

    /**
     * Czysta funkcja: oblicza łączną masę poszczególnych materiałów dla jednego zamówienia.
     */
    public static Map<MaterialType, Double> calculateOrderPackaging(Order order) {
        return order.items().stream()
                .flatMap(item -> item.packagingComponents().stream()
                        .map(comp -> new MaterialWeight(comp.materialType(), comp.weightInGrams() * item.quantity())))
                .collect(Collectors.groupingBy(
                        MaterialWeight::materialType,
                        Collectors.summingDouble(MaterialWeight::weightInGrams)
                ));
    }

    /**
     * Czysta funkcja: agreguje masy materiałów ze strumienia/listy wielu zamówień.
     */
    public static Map<MaterialType, Double> aggregateOrdersPackaging(List<Order> orders) {
        return orders.stream()
                .flatMap(order -> order.items().stream())
                .flatMap(item -> item.packagingComponents().stream()
                        .map(comp -> new MaterialWeight(comp.materialType(), comp.weightInGrams() * item.quantity())))
                .collect(Collectors.groupingBy(
                        MaterialWeight::materialType,
                        Collectors.summingDouble(MaterialWeight::weightInGrams)
                ));
    }

    private record MaterialWeight(MaterialType materialType, double weightInGrams) {}
}
