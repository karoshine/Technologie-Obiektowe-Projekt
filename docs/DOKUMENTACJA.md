# Dokumentacja

## Technologie

| Technologia | Po co |
| --- | --- |
| Java 25 | język projektu |
| Spring Boot 4.2 | konfiguracja aplikacji, wstrzykiwanie zależności, wbudowany serwer |
| Spring Web MVC | REST API (`@RestController`) |
| Spring Data JPA (Hibernate) | mapowanie encji na tabele, repozytoria bez ręcznego SQL |
| Bean Validation | walidacja danych wejściowych i encji adnotacjami |
| Thymeleaf | strony HTML: strona główna i raport |
| H2 | domyślna baza: w pliku `./data/targi` (uruchomienie bez instalacji), w testach w pamięci |
| PostgreSQL | opcjonalna baza produkcyjna, włączana profilem `postgres` |
| springdoc-openapi | dokumentacja API i Swagger UI |
| Apache Commons CSV | eksport i import danych do plików CSV |
| JUnit 5, Mockito, AssertJ | testy |
| Gradle (wrapper) | budowanie bez instalowania Gradle |

## Architektura

Kod jest podzielony według funkcji (package-by-feature) pod pakietem `pl.agh.edu.targi`:
`common`, `firma`, `cennik`, `targi`, `umowa`, `zamowienie`, `naleznosc`, `raport`, `csv`.

W każdym pakiecie obowiązują te same warstwy:

- encja: stan i metody domenowe,
- `…Repository`: dostęp do bazy (Spring Data JPA),
- `…Service`: logika biznesowa i transakcje (`@Transactional`), mapowanie encji na DTO,
- `…Controller`: mapowanie HTTP i walidacja wejścia; przyjmuje i zwraca wyłącznie DTO (`record`).

Błędy obsługuje jedno miejsce, `GlobalExceptionHandler`:

| Wyjątek | Kod HTTP |
| --- | --- |
| `NotFoundException` | 404 |
| `BusinessRuleException` | 409 |
| błędy walidacji, niepoprawny JSON | 400 |

Odpowiedź błędu to JSON `{"status": ..., "komunikat": ..., "szczegoly": [...]}`.

### Konfiguracja bazy (profile Springa)

| Profil | Plik | Baza |
| --- | --- | --- |
| domyślny | `application.properties` | H2 w pliku `./data/targi`, konsola H2 włączona |
| `postgres` | `application-postgres.properties` | PostgreSQL `localhost:5432/targi`; plik nadpisuje tylko dane połączenia |
| testy | `src/test/resources/application.properties` | H2 w pamięci, schemat tworzony i usuwany przy każdym kontekście |

Schemat tabel generuje Hibernate z encji (`ddl-auto=update`), a dialekt SQL wybiera sam na podstawie
połączenia. Dzięki temu ten sam kod działa na obu bazach bez zmian.

## Klasy

Każda osoba opisuje swoje klasy we własnej podsekcji.

### Osoba A: pakiet `common`

#### `NotFoundException`

Wyjątek niekontrolowany (`extends RuntimeException`) dla odwołań do nieistniejącego rekordu.
Drugi konstruktor `(String encja, Long id)` buduje jednolity komunikat, np. „Nie znaleziono: Umowa o id 5”.
Mapowany na 404 przez `GlobalExceptionHandler`.

#### `BusinessRuleException`

Wyjątek niekontrolowany dla naruszeń reguł biznesowych (zajęty NIP, usuwanie rekordu z powiązaniami itp.).
Mapowany na 409.

#### `ErrorResponse`

`record` z polami `status`, `komunikat`, `szczegoly`: jednolity format odpowiedzi błędu.
Metoda fabryczna `of(status, komunikat)` tworzy odpowiedź bez szczegółów.

#### `GlobalExceptionHandler`

`@RestControllerAdvice`: przechwytuje wyjątki ze wszystkich kontrolerów i zamienia je na `ErrorResponse`
z odpowiednim kodem HTTP. Dla błędów walidacji (`MethodArgumentNotValidException`,
`ConstraintViolationException`) zwraca w `szczegoly` listę „pole: komunikat”.
Dzięki temu kontrolery i serwisy tylko rzucają wyjątki i nie znają kodów HTTP.

### Osoba B

### Osoba C

### Osoba D

## Realizacja funkcji m1

| Funkcja m1 | Klasy i metody |
| --- | --- |

## Schemat bazy
