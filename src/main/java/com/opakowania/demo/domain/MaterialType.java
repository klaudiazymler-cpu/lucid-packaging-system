package com.opakowania.demo.domain;

import io.vavr.control.Either;

public sealed interface MaterialType permits
        MaterialType.Paper,
        MaterialType.Plastic,
        MaterialType.Glass,
        MaterialType.Metal {

    record Paper() implements MaterialType {}
    record Plastic() implements MaterialType {}
    record Glass() implements MaterialType {}
    record Metal() implements MaterialType {}

    static Either<String, MaterialType> fromString(String code) {
        if (code == null || code.trim().isBlank()) {
            return Either.left("Kod materiału nie może być pusty.");
        }
        return switch (code.toUpperCase().trim()) {
            case "PAPIER", "PAPER" -> Either.right(new Paper());
            case "PLASTIK", "PLASTIC" -> Either.right(new Plastic());
            case "SZKLO", "SZKŁO", "GLASS" -> Either.right(new Glass());
            case "METAL" -> Either.right(new Metal());
            default -> Either.left("Nieznany typ materiału: " + code);
        };
    }
}
