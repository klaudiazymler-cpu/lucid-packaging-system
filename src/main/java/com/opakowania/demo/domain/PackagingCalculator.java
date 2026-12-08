package com.opakowania.demo.domain;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class PackagingCalculator {

    private static final Set<String> GIFT_SET_SKUS = Set.of(
            "ZK-GS", "ZK-GW", "ZK-RGS", "Weihnacht-6323", "Weihnacht-63"
    );
    private static final int SMALL_BOX_CAPACITY = 4;

    private PackagingCalculator() {}

    public static Map<MaterialType, Double> calculateOrderPackaging(Order order) {
        return order.items().stream()
                .flatMap(item -> item.packagingComponents().stream()
                        .map(comp -> new MaterialWeight(comp.materialType(), comp.weightInGrams() * item.quantity())))
                .collect(Collectors.groupingBy(
                        MaterialWeight::materialType,
                        Collectors.summingDouble(MaterialWeight::weightInGrams)
                ));
    }

    public static List<PackagingComponent> selectShippingBoxes(List<OrderItem> items) {
        if (items == null || items.isEmpty()) {
            return List.of();
        }

        int giftSets = items.stream()
                .filter(item -> isGiftSet(item.productId()))
                .mapToInt(OrderItem::quantity)
                .sum();

        int smallItems = items.stream()
                .filter(item -> !isGiftSet(item.productId()))
                .mapToInt(OrderItem::quantity)
                .sum();

        List<PackagingComponent> boxes = new ArrayList<>();
        MaterialType papier = MaterialType.fromString("PAPIER").get();

        if (giftSets > 0) {
            for (int i = 0; i < giftSets; i++) {
                boxes.add(PackagingComponent.create("Karton wysyłkowy duży", papier, 195.0).get());
                boxes.add(PackagingComponent.create("Taśma papierowa", papier, 4.0).get());
            }
        } else if (smallItems > 0) {
            int smallBoxes = (int) Math.ceil((double) smallItems / SMALL_BOX_CAPACITY);
            for (int i = 0; i < smallBoxes; i++) {
                boxes.add(PackagingComponent.create("Karton wysyłkowy mały", papier, 85.0).get());
                boxes.add(PackagingComponent.create("Taśma papierowa", papier, 4.0).get());
            }
        }

        return List.copyOf(boxes);
    }

    public static boolean isGiftSet(String productId) {
        if (productId == null) {
            return false;
        }
        String normalized = productId.trim();
        return GIFT_SET_SKUS.contains(normalized) || normalized.startsWith("Weihnacht-");
    }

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
