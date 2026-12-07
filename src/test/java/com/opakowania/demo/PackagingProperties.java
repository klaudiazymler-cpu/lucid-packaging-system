package com.opakowania.demo;

import com.opakowania.demo.domain.*;
import net.jqwik.api.*;
import net.jqwik.api.constraints.DoubleRange;
import net.jqwik.api.constraints.IntRange;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PackagingProperties {

    @Property
    void totalWeightScalesLinearlyWithItemQuantity(
            @ForAll @DoubleRange(min = 0.1, max = 5000.0) double unitWeight,
            @ForAll @IntRange(min = 1, max = 500) int quantity
    ) {
        PackagingComponent comp = new PackagingComponent("Test", new MaterialType.Paper(), unitWeight);
        Order order = new Order("ORD", Instant.now(), List.of(new OrderItem("SKU", quantity, List.of(comp))));

        Map<MaterialType, Double> result = PackagingCalculator.calculateOrderPackaging(order);

        assertEquals(unitWeight * quantity, result.get(new MaterialType.Paper()), 0.0001);
    }

    @Property
    void calculatedMassIsNeverNegative(
            @ForAll @DoubleRange(min = 0.01, max = 10000.0) double paperWeight,
            @ForAll @DoubleRange(min = 0.01, max = 10000.0) double plasticWeight,
            @ForAll @IntRange(min = 1, max = 100) int qty
    ) {
        PackagingComponent p1 = new PackagingComponent("P1", new MaterialType.Paper(), paperWeight);
        PackagingComponent p2 = new PackagingComponent("P2", new MaterialType.Plastic(), plasticWeight);
        Order order = new Order("ORD", Instant.now(), List.of(new OrderItem("SKU", qty, List.of(p1, p2))));

        Map<MaterialType, Double> result = PackagingCalculator.calculateOrderPackaging(order);

        result.values().forEach(weight -> assertTrue(weight > 0.0));
    }

    @Property
    void aggregationOfTwoOrdersEqualsSumOfIndividualOrders(
            @ForAll @DoubleRange(min = 1.0, max = 1000.0) double w1,
            @ForAll @DoubleRange(min = 1.0, max = 1000.0) double w2,
            @ForAll @IntRange(min = 1, max = 50) int q1,
            @ForAll @IntRange(min = 1, max = 50) int q2
    ) {
        Order o1 = new Order("O1", Instant.now(), List.of(
                new OrderItem("S1", q1, List.of(new PackagingComponent("C1", new MaterialType.Glass(), w1)))));
        Order o2 = new Order("O2", Instant.now(), List.of(
                new OrderItem("S2", q2, List.of(new PackagingComponent("C2", new MaterialType.Glass(), w2)))));

        double sumSeparate = PackagingCalculator.calculateOrderPackaging(o1).get(new MaterialType.Glass())
                + PackagingCalculator.calculateOrderPackaging(o2).get(new MaterialType.Glass());
        double aggregated = PackagingCalculator.aggregateOrdersPackaging(List.of(o1, o2)).get(new MaterialType.Glass());

        assertEquals(sumSeparate, aggregated, 0.0001);
    }

    @Property
    void addingEmptyOrderDoesNotChangeAggregatedResult(
            @ForAll @DoubleRange(min = 1.0, max = 1000.0) double weight,
            @ForAll @IntRange(min = 1, max = 50) int qty
    ) {
        Order nonEmpty = new Order("O1", Instant.now(), List.of(
                new OrderItem("S1", qty, List.of(new PackagingComponent("C1", new MaterialType.Metal(), weight)))));
        Order empty = new Order("O2", Instant.now(), List.of());

        Map<MaterialType, Double> base = PackagingCalculator.aggregateOrdersPackaging(List.of(nonEmpty));
        Map<MaterialType, Double> withEmpty = PackagingCalculator.aggregateOrdersPackaging(List.of(nonEmpty, empty));

        assertEquals(base, withEmpty);
    }
}