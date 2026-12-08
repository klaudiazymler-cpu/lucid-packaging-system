# System ewidencji masy opakowań (LUCID / VerpackG)

Aplikacja webowa napisana w Javie 21 z wykorzystaniem Spring Boot i Spring WebFlux. Służy do ewidencjonowania, obliczania i raportowania masy opakowań wprowadzanych na rynek niemiecki zgodnie z wymaganiami VerpackG oraz rejestru LUCID (ZSVR).

Projekt powstał na potrzeby przedmiotu *Programowanie aplikacji internetowych w językach funkcyjnych* oraz jako praktyczne narzędzie wspierające obsługę sklepu e-commerce Zyml’R Kaffee.

## Główne funkcje

- **Słownik komponentów opakowaniowych** – 9 predefiniowanych komponentów, obejmujących opakowania jednostkowe i wysyłkowe, z walidacją danych wejściowych.
- **Model materiałów** – obsługa czterech typów materiałów: papier, plastik, szkło i metal. Początkowe dane wykorzystują trzy z nich: papier, plastik i szkło.
- **Przypisywanie opakowań do produktów** – 22 predefiniowane SKU w bazie startowej, możliwość przypisywania komponentów pojedynczo oraz grupowo.
- **Obliczanie masy opakowań** – kalkulacja całkowitej masy komponentów dla pojedynczych zamówień oraz produktów identyfikowanych przez SKU, z podziałem na typy materiałów.
- **Raportowanie PDF** – generowanie raportów masy opakowań w trzech językach: polskim, niemieckim i angielskim (PL / DE / EN).
- **Integracja z WooCommerce REST API** – pobieranie zrealizowanych zamówień ze sklepu, agregowanie ilości produktów i generowanie zbiorczego raportu PDF.
- **Interfejs webowy** – obsługa aplikacji z poziomu przeglądarki, z możliwością wyboru języka interfejsu.

## Technologie

| Obszar | Technologia |
|---|---|
| Język programowania | Java 21 |
| Framework | Spring Boot 4.1.1 |
| Warstwa HTTP | Spring WebFlux, Project Reactor |
| Programowanie funkcyjne | Vavr (`Either`, `Validation`) |
| Baza danych | H2 |
| Dostęp do bazy | Spring Data R2DBC |
| Generowanie PDF | OpenPDF 1.3.40 |
| Testy jednostkowe | JUnit 5 |
| Testy właściwościowe | jQwik 1.8.2 |
| Testy API | WebTestClient |
| Pokrycie kodu | JaCoCo 0.8.12 |
| System budowania | Apache Maven |

## Architektura

Projekt wykorzystuje podejście **Functional Core, Imperative Shell**, oddzielając czystą logikę biznesową od operacji wejścia/wyjścia.

Główne moduły:

- `domain` – niemutowalny model dziedziny, typy sumacyjne i produktowe, kalkulator masy opakowań oraz walidacja.
- `api` – kontroler REST, obsługa żądań HTTP i mapowanie błędów na odpowiedzi.
- `repository` – reaktywne repozytoria R2DBC i encje bazodanowe.
- `service` – integracja z WooCommerce REST API oraz generowanie raportów PDF.

Model domenowy wykorzystuje rekordy Java (`record`) i zapieczętowany interfejs (`sealed interface`). Błędy są reprezentowane jako wartości za pomocą `Either` i `Validation` z biblioteki Vavr. Walidacja danych wejściowych umożliwia zebranie wielu błędów jednocześnie.

Logika obliczeniowa jest realizowana przez czyste funkcje, natomiast operacje bazodanowe, komunikacja HTTP i generowanie dokumentów znajdują się w warstwie zewnętrznej.

## REST API

API zostało zaimplementowane w Spring WebFlux i udostępnia 10 endpointów REST, w tym 8 zwracających dane JSON oraz 2 generujące dokumenty PDF.

Adres bazowy:

`/api/packaging`

| Metoda | Endpoint | Opis | Odpowiedź |
|---|---|---|---|
| GET | `/components` | Pobieranie wszystkich komponentów | 200 OK |
| GET | `/components/{id}` | Pobieranie komponentu według ID | 200 OK, 404 Not Found |
| POST | `/components` | Dodawanie komponentu z walidacją | 201 Created, 400 Bad Request |
| GET | `/products/{productIdentifier}/packaging` | Pobieranie komponentów przypisanych do SKU | 200 OK |
| POST | `/products/assign` | Przypisywanie komponentu do produktu | 201 Created |
| POST | `/products/assign-batch` | Zbiorcze przypisywanie komponentów w transakcji | 200 OK |
| POST | `/calculate` | Obliczanie masy na podstawie ID komponentów | 200 OK, 400 Bad Request |
| POST | `/calculate-by-products` | Obliczanie masy na podstawie SKU produktów | 200 OK, 400 Bad Request |
| POST | `/report/pdf` | Generowanie raportu PDF dla zamówienia | 200 OK, 400 Bad Request |
| GET | `/report/woocommerce-pdf` | Generowanie raportu PDF na podstawie zamówień WooCommerce | 200 OK, 204 No Content, 400 Bad Request |

Endpointy wykorzystują reaktywne typy `Mono` i `Flux`. Strumieniowe przetwarzanie danych jest wykorzystywane m.in. podczas pobierania komponentów i zbiorczego przypisywania opakowań.

Operacje HTTP można testować lokalnie, np. pod adresem:

`http://localhost:8080/api/packaging/components`

## Przykładowe żądania API

Dodanie komponentu opakowaniowego:

```http
POST /api/packaging/components
Content-Type: application/json
```

```json
{
  "name": "Doypack 200g",
  "materialType": "PLASTIK",
  "weightInGrams": 14.5
}
```

Obliczenie masy na podstawie produktów:

```http
POST /api/packaging/calculate-by-products
Content-Type: application/json
```

```json
{
  "items": [
    {
      "productIdentifier": "ZK-YB-200",
      "quantity": 2
    }
  ]
}
```

Przykładowa odpowiedź:

```json
{
  "orderId": "generated-order-id",
  "totalWeightInGrams": 208.0,
  "weightsByMaterial": {
    "Plastic": 29.0,
    "Paper": 179.0
  }
}
```

Wartości w przykładzie mają charakter poglądowy.

## Baza danych

Aplikacja wykorzystuje relacyjną bazę H2 z reaktywnym dostępem przez Spring Data R2DBC.

Schemat bazy znajduje się w pliku:

`src/main/resources/schema.sql`

Główne tabele:

- `PACKAGING_COMPONENTS` – słownik komponentów opakowaniowych.
- `PRODUCT_PACKAGING` – przypisania komponentów do produktów i ich ilości.

Baza danych oraz dane początkowe są inicjalizowane automatycznie podczas uruchomienia aplikacji.

Dane są domyślnie przechowywane lokalnie w katalogu `./data/packagingdb`.

Operacja zbiorczego przypisywania komponentów do produktu wykorzystuje `@Transactional`, zapewniając atomowość zapisu.

## Uruchomienie lokalne

### Wymagania

- JDK 21
- Apache Maven 3.9 lub nowszy
- Przeglądarka internetowa

Baza H2 jest wbudowana i nie wymaga osobnej instalacji.

### Budowanie projektu

```bash
mvn clean package
```

### Uruchomienie aplikacji

```bash
m
