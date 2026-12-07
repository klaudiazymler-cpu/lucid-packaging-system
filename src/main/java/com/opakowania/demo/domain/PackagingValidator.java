package com.opakowania.demo.domain;

import io.vavr.collection.Seq;
import io.vavr.control.Validation;

public final class PackagingValidator {

    private PackagingValidator() {}

    public static Validation<Seq<String>, PackagingComponent> validateComponent(
            String name,
            String materialCode,
            double weight
    ) {
        return Validation.combine(
                validateName(name),
                validateMaterialCode(materialCode),
                validateWeight(weight)
        ).ap((validName, validMaterial, validWeight) ->
                new PackagingComponent(validName, validMaterial, validWeight)
        );
    }

    private static Validation<String, String> validateName(String name) {
        return (name != null && !name.trim().isBlank())
                ? Validation.valid(name.trim())
                : Validation.invalid("Nazwa komponentu nie może być pusta.");
    }

    private static Validation<String, MaterialType> validateMaterialCode(String code) {
        return MaterialType.fromString(code)
                .mapLeft(err -> "Niedozwolony typ materiału: '" + code + "'. Dopuszczalne: PAPIER, PLASTIK, SZKLO, METAL.")
                .toValidation();
    }

    private static Validation<String, Double> validateWeight(double weight) {
        return (weight > 0.0)
                ? Validation.valid(weight)
                : Validation.invalid("Masa musi być większa od 0 (podano: " + weight + ").");
    }
}
