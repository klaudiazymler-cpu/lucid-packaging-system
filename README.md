# System ewidencji masy opakowań (LUCID / VerpackG)

Aplikacja webowa napisana w Javie (Spring WebFlux + R2DBC) do obliczania masy opakowań wprowadzanych na rynek niemiecki zgodnie z wymogami rejestru LUCID (ustawa VerpackG) oraz generowania raportów PDF (PL / DE / EN).

Projekt powstał na potrzeby zaliczenia przedmiotu *Programowanie aplikacji internetowych w językach funkcyjnych* oraz do obsługi realnego sklepu e-commerce.

## Główne funkcje
- Słownik komponentów opakowaniowych (9 frakcji materiałowych, m.in. papier/tektura, tworzywa sztuczne, szkło, folia) z walidacją danych wejściowych.
- Przypisywanie receptur opakowań do konkretnych produktów (22 predefiniowane SKU w bazie startowej).
- Przeliczanie łącznej masy opakowań dla pojedynczych zamówień oraz zestawień okresowych (z wykluczeniem opakowań trwałych/prezentowych niepodlegających opłacie recyklingowej).
- Generowanie raportów PDF w trzech językach (`pl`, `de`, `en`) za pomocą biblioteki OpenPDF.
- Integracja z WooCommerce REST API do automatycznego pobierania zrealizowanych zamówień.

## Technologie
- **Java 21** + **Spring Boot 3 (WebFlux)**
- **Vavr** (`Either`, `Validation`) – obsługa błędów i walidacji bez rzucania wyjątków
- **Spring Data R2DBC** + **H2** (baza wbudowana ze schematem startowym `schema.sql`)
- **OpenPDF** – generowanie raportów PDF
- **JUnit 5**, **WebTestClient**, **jQwik** – testy jednostkowe, integracyjne oraz property-based

## Uruchomienie lokalne

```bash
./mvnw spring-boot:run
