# Dokumentacja

## Technologie

| Technologia | Wytłumaczenie |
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

### Osoba A: model domeny (etap 1)

Wspólne zasady encji:
- każda encja ma chroniony konstruktor bezargumentowy (wymóg JPA) i publiczny konstruktor z polami wymaganymi;
- identyfikatory nadaje baza (`GenerationType.IDENTITY`);
- relacje `@ManyToOne` i `@OneToOne` są leniwe (`FetchType.LAZY`) i nie mają kaskadowego usuwania;
- ograniczenia są w dwóch miejscach: w kolumnach (`nullable`, `unique`, `precision`) i w adnotacjach Bean Validation,
  które Hibernate sprawdza przed każdym zapisem; dzięki temu niepoprawne dane nie trafią do bazy także z importu CSV;
- enumy zapisywane są jako tekst (`EnumType.STRING`), więc zmiana kolejności stałych nie psuje danych.

#### Pakiet `firma`

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `Adres` | obiekt wartości: ulica, kod pocztowy (`NN-NNN`), miasto; osadzony w tabeli `firma` | `@Embeddable`, `equals`/`hashCode` po wartościach |
| `Firma` | wspólne dane każdej firmy: nazwa, NIP (10 cyfr, unikalny), adres, przedstawiciel, e-mail | klasa abstrakcyjna, dziedziczenie `@Inheritance(JOINED)` |
| `FirmaKlient` | firma wystawiająca się na targach; dodatkowe pole `branza` | dziedziczy po `Firma` |
| `BiuroTargow` | organizator targów, strona umów | dziedziczy po `Firma` |
| `DostawcaUslug` | wykonawca usług; pole `rodzajUslugi` (w m1 tylko `ZABUDOWA`) | dziedziczy po `Firma` |
| `RodzajUslugi` | rodzaje usług dostawców | enum |
| `FirmaRepository` | dostęp do całej hierarchii; `existsByNip` sprawdza NIP we wszystkich typach firm | repozytorium polimorficzne |
| `FirmaBaseRepository<T extends Firma>` | wspólne repozytorium typów firm z `findByNip` | interfejs generyczny, `@NoRepositoryBean` |
| `FirmaKlientRepository`, `BiuroTargowRepository`, `DostawcaUslugRepository` | repozytoria konkretnych typów | rozszerzają `FirmaBaseRepository` z konkretnym typem |

Strategia `JOINED` tworzy tabelę `firma` ze wspólnymi kolumnami i po jednej tabeli na podklasę, połączonej
kluczem głównym. Kolumna `nip` jest tylko w tabeli `firma`, więc jedno ograniczenie `UNIQUE` pilnuje
unikalności NIP w całej hierarchii: klient i dostawca nie mogą mieć tego samego NIP.

#### Pakiet `cennik`

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `TypStoiska` | powierzchnia pod własną zabudowę albo stoisko zabudowane przez organizatora | enum |
| `Strefa` | pawilon centralny, pawilon boczny, teren zewnętrzny | enum |
| `PozycjaCennika` | cena za m² dla pary (typ stoiska, strefa); para jest unikalna (`@UniqueConstraint`) | encja |
| `PozycjaCennikaRepository` | `findByTypStoiskaAndStrefa` | Spring Data JPA |

#### Pakiet `targi`

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `Targi` | edycja targów: unikalna nazwa, daty od–do; należy do jednego `BiuroTargow` | encja, `@ManyToOne` |
| `TargiRepository` | `findByNazwa`; `existsByBiuroId` (blokada usunięcia biura, które ma targi) | Spring Data JPA |

#### Pakiet `umowa`

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `Umowa` | umowa biura z klientem na dane targi; unikalny numer nadawany przez system; lista zamówień tylko do odczytu | encja, `@ManyToOne` ×3, `@OneToMany(mappedBy)` |
| `UmowaRepository` | `findByNumer`; `existsByKlientId`, `existsByBiuroId` (blokady usuwania firm) | Spring Data JPA |

#### Pakiet `zamowienie`

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `Zamowienie` | wspólne dane zamówienia: numer, data złożenia, umowa; deklaruje `obliczKwote()` | klasa abstrakcyjna, metoda abstrakcyjna, `@Inheritance(JOINED)` |
| `ZamowienieStoiska` | zamówienie stoiska: powierzchnia, pozycja cennika, opcjonalny wykonawca; `obliczKwote()` = powierzchnia × cena za m², skala 2, `HALF_UP` | dziedziczy po `Zamowienie`, nadpisanie metody (polimorfizm) |
| `ZamowienieRepository` | `findByNumer` (zwraca właściwą podklasę), `existsByUmowaId` | repozytorium polimorficzne |
| `ZamowienieStoiskaRepository` | `existsByPozycjaCennikaId`, `existsByWykonawcaId` (blokady usuwania) | Spring Data JPA |

`Zamowienie` jest abstrakcyjne, bo w m2 dojdą zamówienia wyposażenia i usług. Kod, który liczy kwoty
(należności, raport), woła `obliczKwote()` na typie bazowym i nie musi znać konkretnego rodzaju zamówienia.

#### Pakiet `naleznosc`

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `StatusNaleznosci` | `NIEOPLACONA`, `OPLACONA` | enum |
| `Naleznosc` | kwota, termin płatności, status, data opłaty; dokładnie jedna na zamówienie (`@OneToOne`, unikalny klucz obcy) | encja, odwołanie do typu bazowego `Zamowienie` |
| `NaleznoscRepository` | `findByZamowienieId`, `findByZamowienieNumer`, `findByStatus` | Spring Data JPA |

### Osoba B

### Osoba C

### Osoba D

## Realizacja funkcji m1

| Funkcja m1 | Klasy i metody |
| --- | --- |

## Schemat bazy

Tabele generuje Hibernate z encji. Klucze obce wskazują tabelę docelową.

| Tabela | Kolumny | Ograniczenia |
| --- | --- | --- |
| `firma` | `id`, `nazwa`, `nip`, `ulica`, `kod_pocztowy`, `miasto`, `przedstawiciel`, `email` | `nip` UNIQUE |
| `firma_klient` | `id` → `firma`, `branza` | |
| `biuro_targow` | `id` → `firma` | |
| `dostawca_uslug` | `id` → `firma`, `rodzaj_uslugi` | |
| `pozycja_cennika` | `id`, `typ_stoiska`, `strefa`, `cena_za_m2` | (`typ_stoiska`, `strefa`) UNIQUE |
| `targi` | `id`, `nazwa`, `data_od`, `data_do`, `biuro_id` → `biuro_targow` | `nazwa` UNIQUE |
| `umowa` | `id`, `numer`, `data_zawarcia`, `klient_id` → `firma_klient`, `biuro_id` → `biuro_targow`, `targi_id` → `targi` | `numer` UNIQUE |
| `zamowienie` | `id`, `numer`, `data_zlozenia`, `umowa_id` → `umowa` | `numer` UNIQUE |
| `zamowienie_stoiska` | `id` → `zamowienie`, `powierzchnia_m2`, `pozycja_cennika_id` → `pozycja_cennika`, `wykonawca_id` → `dostawca_uslug` (NULL dozwolony) | |
| `naleznosc` | `id`, `kwota`, `termin_platnosci`, `status`, `data_oplaty`, `zamowienie_id` → `zamowienie` | `zamowienie_id` UNIQUE |

Na H2 Hibernate tworzy też pomocnicze tabele `HT_…` i `HTE_…` dla hierarchii `JOINED`. Używa ich przy
masowych operacjach `UPDATE` i `DELETE` na wielu tabelach naraz. Nie przechowują danych domenowych.
