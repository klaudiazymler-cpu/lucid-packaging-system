package com.opakowania.demo;

import com.opakowania.demo.domain.*;
import io.vavr.collection.Seq;
import io.vavr.control.Validation;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class PackagingDomainTest {

    @Test
    void shouldCalculatePackagingWeightsForSingleOrder() {
        PackagingComponent box = new PackagingComponent("Karton", new MaterialType.Paper(), 140.0);
        PackagingComponent filler = new PackagingComponent("Wypełniacz", new MaterialType.Paper(), 35.0);
        PackagingComponent bag = new PackagingComponent("Doypack", new MaterialType.Plastic(), 16.0);

        OrderItem item1 = new OrderItem("Weihnacht-632", 2, List.of(box, filler));
        OrderItem item2 = new OrderItem("ZK-WB-200", 3, List.of(bag));
        Order order = new Order("ORD-1", Instant.now(), List.of(item1, item2));

        Map<MaterialType, Double> result = PackagingCalculator.calculateOrderPackaging(order);

        assertEquals(350.0, result.get(new MaterialType.Paper()), 0.001);
        assertEquals(48.0, result.get(new MaterialType.Plastic()), 0.001);
        assertNull(result.get(new MaterialType.Glass()));
    }

    @Test
    void shouldAggregateMultipleOrders() {
        PackagingComponent glassJar = new PackagingComponent("Słoik", new MaterialType.Glass(), 200.0);
        Order order1 = new Order("ORD-1", Instant.now(), List.of(new OrderItem("SKU-1", 1, List.of(glassJar))));
        Order order2 = new Order("ORD-2", Instant.now(), List.of(new OrderItem("SKU-1", 2, List.of(glassJar))));

        Map<MaterialType, Double> total = PackagingCalculator.aggregateOrdersPackaging(List.of(order1, order2));

        assertEquals(600.0, total.get(new MaterialType.Glass()), 0.001);
    }

    @Test
    void shouldAccumulateAllValidationErrorsAtOnce() {
        Validation<Seq<String>, PackagingComponent> invalidResult =
                PackagingValidator.validateComponent("   ", "DREWNO", -5.0);

        assertTrue(invalidResult.isInvalid());
        assertEquals(3, invalidResult.getError().size());
    }

    @Test
    void shouldValidateCorrectComponentAndParseAllMaterialTypes() {
        Validation<Seq<String>, PackagingComponent> valid =
                PackagingValidator.validateComponent("  Puszka  ", "metal", 50.5);

        assertTrue(valid.isValid());
        assertEquals("Puszka", valid.get().name());
        assertEquals(new MaterialType.Metal(), valid.get().materialType());
        assertEquals(50.5, valid.get().weightInGrams(), 0.001);
    }

    @Test
    void shouldReturnErrorsAsValuesAndEnforceNullSafetyAndImmutability() {
        assertTrue(MaterialType.fromString("NIEZNANY").isLeft());
        assertTrue(MaterialType.fromString(null).isLeft());
        assertTrue(PackagingComponent.create(null, new MaterialType.Paper(), 10.0).isLeft());
        assertTrue(PackagingComponent.create("Ok", null, 10.0).isLeft());
        assertTrue(PackagingComponent.create("Ok", new MaterialType.Paper(), 0.0).isLeft());
        assertTrue(OrderItem.create("SKU", 0, List.of()).isLeft());
        assertTrue(Order.create(null, Instant.now(), List.of()).isLeft());
        assertTrue(Order.create("ORD-1", null, List.of()).isLeft());

        assertThrows(NullPointerException.class,
                () -> new PackagingComponent(null, new MaterialType.Paper(), 10.0));
        assertThrows(NullPointerException.class,
                () -> new PackagingComponent("Ok", null, 10.0));
        assertThrows(NullPointerException.class,
                () -> new Order(null, Instant.now(), List.of()));
        assertThrows(NullPointerException.class,
                () -> new Order("ORD-1", null, List.of()));

        Order order = new Order("ORD-1", Instant.now(), List.of());
        assertThrows(UnsupportedOperationException.class, () -> order.items().clear());
    }
}
