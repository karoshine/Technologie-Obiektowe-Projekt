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
| HTML, CSS, JavaScript (`fetch`) | panel użytkownika w `src/main/resources/static`, bez frameworka i bez etapu budowania |
| H2 | domyślna baza: w pliku `./data/targi` (uruchomienie bez instalacji), w testach w pamięci |
| PostgreSQL | opcjonalna baza produkcyjna, włączana profilem `postgres` |
| springdoc-openapi | dokumentacja API i Swagger UI |
| Apache Commons CSV | eksport i import danych do plików CSV |
| JUnit 5, Mockito, AssertJ | testy |
| Gradle (wrapper) | budowanie bez instalowania Gradle |

## Architektura

Kod jest podzielony według funkcji (package-by-feature) pod pakietem `pl.agh.edu.targi`:
`common`, `auth`, `firma`, `cennik`, `usluga`, `targi`, `umowa`, `zamowienie`, `naleznosc`, `raport`, `csv`.

W każdym pakiecie obowiązują te same warstwy:

- encja: stan i metody domenowe,
- `…Repository`: dostęp do bazy (Spring Data JPA),
- `…Service`: logika biznesowa i transakcje (`@Transactional`), mapowanie encji na DTO,
- `…Controller`: mapowanie HTTP i walidacja wejścia; przyjmuje i zwraca wyłącznie DTO (`record`).

Błędy obsługuje jedno miejsce, `GlobalExceptionHandler`:

| Wyjątek | Kod HTTP |
| --- | --- |
| `ForbiddenException` | 403 |
| `NotFoundException` | 404 |
| `BusinessRuleException` | 409 |
| błędy walidacji, niepoprawny JSON, błędne argumenty/nagłówki (`IllegalArgumentException`) | 400 |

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

#### `ForbiddenException`

Wyjątek niekontrolowany (`extends RuntimeException`) dla prób wykonania operacji bez wymaganych uprawnień roli
lub odczytu zasobu należącego do innego dostawcy usług. Mapowany na 403 przez `GlobalExceptionHandler`.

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

#### Diagram klas

![Model domeny](diagramy/model.png)

Źródło diagramu: [`diagramy/model.puml`](diagramy/model.puml) (PlantUML).

Jak czytać diagram:

| Oznaczenie | Znaczenie |
| --- | --- |
| kółko `C` | zwykła klasa |
| kółko `A`, nazwa pochyłą | klasa abstrakcyjna (`Firma`, `Zamowienie`); nie da się utworzyć jej obiektu |
| kółko `E` | enum, pod nazwą wypisane są jego wartości |
| `<<Embeddable>>` | klasa osadzana w tabeli właściciela (`Adres` w `Firma`), bez własnej tabeli |
| `-` przy polu | pole prywatne |
| `+` przy metodzie | metoda publiczna; pochyła `obliczKwote()` jest abstrakcyjna, `ZamowienieStoiska` ją implementuje |
| `{unique}` | wartość musi być unikalna (np. `nip`, `numer`) |
| ciągła linia z pustym trójkątem | dziedziczenie (trójkąt przy klasie bazowej) |
| ciągła linia ze strzałką | asocjacja skierowana: klasa przy początku strzałki ma pole z referencją do klasy przy grocie |
| ciągła linia bez strzałki | asocjacja dwukierunkowa (`Umowa` ma listę `zamowienia`, a `Zamowienie` ma pole `umowa`) |
| ciągła linia z pełnym rombem | kompozycja: `Adres` nie istnieje bez `Firma` |
| linia przerywana ze strzałką | zależność: klasa używa typu (pole typu enum), bez relacji w bazie |
| `1` | dokładnie jeden obiekt |
| `0..1` | zero lub jeden obiekt (relacja opcjonalna) |
| `*` lub `0..*` | zero lub wiele obiektów |

Przykłady: jedna `Umowa` ma `0..*` zamówień, a każde zamówienie należy do dokładnie jednej umowy;
zamówienie ma co najwyżej jedną należność (`0..1`), a należność dotyczy dokładnie jednego zamówienia;
`wykonawca` w `ZamowienieStoiska` jest opcjonalny (`0..1`), bo przy własnej zabudowie nie ma dostawcy usług.

#### Pakiet `firma`

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `Adres` | obiekt wartości: ulica, kod pocztowy (`NN-NNN`), miasto; osadzony w tabeli `firma` | `@Embeddable`, `equals`/`hashCode` po wartościach |
| `Firma` | wspólne dane każdej firmy: nazwa, NIP (10 cyfr, unikalny), adres, przedstawiciel, e-mail | klasa abstrakcyjna, dziedziczenie `@Inheritance(JOINED)` |
| `FirmaKlient` | firma wystawiająca się na targach; dodatkowe pole `branza` | dziedziczy po `Firma` |
| `BiuroTargow` | organizator targów, strona umów | dziedziczy po `Firma` |
| `DostawcaUslug` | wykonawca usług targowych; pole `rodzajUslugi` określa specjalizację dostawcy | dziedziczy po `Firma` |
| `RodzajUslugi` | rodzaje usług dostawców: `ZABUDOWA`, `MEDIA`, `WYDAWCA_KATALOGU`, `RESTAURACJA`, `HOTEL`, `PARKING`, `KOMISJA_KONKURSOWA`, `PLASTYK` | enum |
| `FirmaRepository` | dostęp do całej hierarchii; `existsByNip` sprawdza NIP we wszystkich typach firm | repozytorium polimorficzne |
| `FirmaBaseRepository<T extends Firma>` | wspólne repozytorium typów firm z `findByNip` | interfejs generyczny, `@NoRepositoryBean` |
| `FirmaKlientRepository`, `BiuroTargowRepository`, `DostawcaUslugRepository` | repozytoria konkretnych typów (`DostawcaUslugRepository` dodatkowo `findByRodzajUslugi`) | rozszerzają `FirmaBaseRepository` z konkretnym typem |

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

#### Pakiet `usluga`

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `JednostkaMiary` | jednostki rozliczeniowe usług dodatkowych: sztukowe/całkowite (`SZT`, `STRONA`, `OSOBA`, `NOCLEG`, `PRODUKT`) oraz ciągłe (`M`, `M2`); metoda `czyWymagaCalkowitej()` | enum z logiką domenową |
| `PozycjaCennikaUslug` | pozycja cennika usług dodatkowych: unikalny `kod`, `nazwa`, `rodzajUslugi`, `jednostka`, `cenaJednostkowa` (skala 2), flaga `wymagaZabudowyOrganizatora` (usługi dostępne wyłącznie dla stoiska zabudowanego przez organizatora) oraz `wymagaSzczegolow` z opisem wymaganego uzupełnienia | encja, Bean Validation |
| `PozycjaCennikaUslugRepository` | `findByKod`, `findByRodzajUslugi`, `findByWymagaZabudowyOrganizatora` | Spring Data JPA |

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
| `ZamowienieUslugi` | zamówienie usługi dodatkowej: ilość, opcjonalne szczegóły (np. numery rejestracyjne pojazdów, opisy produktów do konkursu), pozycja cennika usług, wymagany wykonawca (`DostawcaUslug`); `obliczKwote()` = ilość × cena jednostkowa, skala 2, `HALF_UP` | dziedziczy po `Zamowienie`, nadpisanie metody (polimorfizm) |
| `ZamowienieRepository` | `findByNumer`, `findByNumerStartingWith`, `existsByUmowaId`, `findByUmowaId` (zwraca polimorficznie stoiska i usługi) | repozytorium polimorficzne |
| `ZamowienieStoiskaRepository` | `existsByPozycjaCennikaId`, `existsByWykonawcaId`, `findByWykonawcaId`, `findByUmowaId`, `existsByUmowaId`, `existsByUmowaIdAndPozycjaCennikaTypStoiska` | Spring Data JPA |
| `ZamowienieUslugiRepository` | `existsByPozycjaCennikaUslugId`, `existsByWykonawcaId`, `findByWykonawcaId`, `findByUmowaId` | Spring Data JPA |

`Zamowienie` jest abstrakcyjne i stanowi bazę dla `ZamowienieStoiska` oraz `ZamowienieUslugi`. Kod, który liczy kwoty
(należności, raporty, księgowość), woła `obliczKwote()` na typie bazowym i działa polimorficznie dla obu rodzajów zamówień.

#### Pakiet `naleznosc`

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `StatusNaleznosci` | `NIEOPLACONA`, `OPLACONA` | enum |
| `Naleznosc` | kwota, termin płatności, status, data opłaty; dokładnie jedna na zamówienie (`@OneToOne`, unikalny klucz obcy) | encja, odwołanie do typu bazowego `Zamowienie` |
| `NaleznoscRepository` | `findByZamowienieId`, `findByZamowienieNumer`, `findByStatus` | Spring Data JPA |

#### Pakiet `auth` (szkielet uprawnień — m2 etap 0)

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `RolaUzytkownika` | role użytkowników systemu w kamieniu m2: `BIURO` (pełny dostęp), `KSIEGOWOSC` (odczyt danych i rozliczenia finansowe), `DOSTAWCA` (podgląd katalogów i wyłącznie własnych zamówień) | enum |
| `KontekstUzytkownika` | powiązanie aktywnej roli z opcjonalnym identyfikatorem dostawcy (`dostawcaId`); metoda `domyslny()` zwraca `(BIURO, null)` | `record` |
| `AktualnyUzytkownik` | przechowuje `KontekstUzytkownika` dla bieżącego wątku żądania HTTP (`pobierz`, `ustaw`, `wyczysc`); przy braku ustawionego kontekstu zwraca `BIURO`, zachowując kompatybilność z wywołaniami bez nagłówków | `@Component`, `ThreadLocal` |
| `UprawnieniaService` | weryfikuje prawa dostępu (`wymagajBiura`, `wymagajBiuraLubKsiegowosci`, `czyWidziZamowienie`, `wymagajOdczytuZamowienia`) i zgłasza `ForbiddenException` (`403`) | `@Service` |

### Osoba A: moduł Firmy (etap 2A)

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `AdresDto` | adres w API z walidacją (kod `NN-NNN`); `from(Adres)` i `toAdres()` mapują go na obiekt wartości encji | `record`, Bean Validation |
| `FirmaRequest` | wspólne dane wejściowe każdej firmy: `nazwa()`, `nip()`, `adres()`, `przedstawiciel()`, `email()` | interfejs implementowany przez rekordy |
| `KlientRequest`, `BiuroRequest`, `DostawcaRequest` | dane wejściowe `POST`/`PUT` danego typu firmy z walidacją pól | `record` implementujący `FirmaRequest` |
| `KlientResponse`, `BiuroResponse`, `DostawcaResponse` | dane wyjściowe; metoda fabryczna `from(encja)` | `record` |
| `AbstractFirmaService<T extends Firma, Q extends FirmaRequest, R>` | wspólny CRUD firm: `findAll`, `findById`, `create`, `update`, `delete`; sprawdza unikalność NIP w całej hierarchii (`FirmaRepository`), rzuca `NotFoundException` i `BusinessRuleException` | klasa abstrakcyjna, typy generyczne, wzorzec Template Method |
| `FirmaKlientService` | CRUD klientów; usunięcie zablokowane, gdy klient ma umowy (`UmowaRepository.existsByKlientId`) | dziedziczy po `AbstractFirmaService` |
| `BiuroTargowService` | CRUD biur; usunięcie zablokowane, gdy biuro organizuje targi lub ma umowy | dziedziczy po `AbstractFirmaService` |
| `DostawcaUslugService` | CRUD dostawców; usunięcie zablokowane, gdy dostawca jest wykonawcą zamówienia stoiska | dziedziczy po `AbstractFirmaService` |
| `FirmaKlientController`, `BiuroTargowController`, `DostawcaUslugController` | REST pod `/api/klienci`, `/api/biura`, `/api/dostawcy`; walidacja wejścia (`@Valid`), kody 200/201/204 | `@RestController` |

`AbstractFirmaService` ustala stały przebieg każdej operacji (pobranie, kontrola NIP, zapis, mapowanie na DTO).
Podklasy dostarczają tylko kroki zależne od typu firmy: `utworz`, `uzupelnijPolaWlasne`, `doResponse`,
`sprawdzCzyMoznaUsunac`, `nazwaTypu`. Parametry generyczne wiążą typ encji, żądania i odpowiedzi, więc
kompilator pilnuje zgodności typów bez rzutowań. Rekordy nie mogą po sobie dziedziczyć, dlatego wspólne pola
żądań opisuje interfejs `FirmaRequest`; akceptory rekordów implementują jego metody automatycznie.

### Osoba B: cennik, targi i umowy (etap 2B)

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `PozycjaCennikaRequest`, `PozycjaCennikaResponse` | dane wejściowe i wyjściowe cennika (`typStoiska`, `strefa`, `cenaZaM2 > 0`); metoda fabryczna `from(encja)` | `record`, Bean Validation |
| `PozycjaCennikaService` | CRUD pozycji cennika; pilnuje unikalności pary `(typStoiska, strefa)`, normalizuje cenę do skali 2 (`HALF_UP`), blokuje usunięcie pozycji użytej w zamówieniu (`ZamowienieStoiskaRepository.existsByPozycjaCennikaId`) | `@Service`, `@Transactional`, `BigDecimal` |
| `PozycjaCennikaController` | REST CRUD pod `/api/cennik` (`GET`, `GET /{id}`, `POST` 201, `PUT /{id}`, `DELETE /{id}` 204) z walidacją `@Valid` | `@RestController` |
| `TargiRequest`, `TargiResponse` | dane wejściowe i wyjściowe targów (`nazwa`, `dataOd`, `dataDo`, `biuroId`, `nazwaBiura`); walidacja `dataOd <= dataDo` przez `@AssertTrue` | `record`, Bean Validation |
| `TargiService` | CRUD targów; weryfikuje zakres dat, unikalność nazwy (`409`) oraz istnienie biura (`BiuroTargowRepository` → `404`) | `@Service`, `@Transactional` |
| `TargiController` | REST CRUD pod `/api/targi` (`GET`, `GET /{id}`, `POST` 201, `PUT /{id}`, `DELETE /{id}` 204) | `@RestController` |
| `NumerUmowyGenerator` | wyznacza kolejny numer umowy `UM/{rok}/{NNNN}` po najwyższym istniejącym numerze w danym roku (`UmowaRepository.findByNumerStartingWith`) | komponent Springa, strumienie |
| `UmowaRequest`, `UmowaResponse` | dane wejściowe i wyjściowe umowy (bez numeru w żądaniu, bo numer nadaje system); metoda fabryczna `from(encja)` | `record`, Bean Validation |
| `UmowaService` | CRUD umów; sprawdza istnienie klienta, biura i targów (`404`), zgodność biura targów z biurem umowy (`409`), nie zmienia numeru przy `PUT`, blokuje usunięcie umowy mającej zamówienia (`ZamowienieRepository.existsByUmowaId` → `409`) | `@Service`, `@Transactional`, wstrzykiwanie przez konstruktor |
| `UmowaController` | REST CRUD pod `/api/umowy` (`GET`, `GET /{id}`, `POST` 201, `PUT /{id}`, `DELETE /{id}` 204) | `@RestController` |

### Osoba C: zamówienia stoisk, należności i raport (etap 2C)

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `NumerZamowieniaGenerator` | wyznacza kolejny numer zamówienia w formacie `ZAM/{rok}/{NNNN}` po najwyższym istniejącym numerze w danym roku (`ZamowienieRepository.findByNumerStartingWith`) | komponent Springa, strumienie |
| `ZamowienieStoiskaRequest` | dane wejściowe `POST`/`PUT` zamówienia stoiska z walidacją (`powierzchniaM2 > 0`) | `record`, Bean Validation |
| `ZamowienieStoiskaResponse` | dane wyjściowe zamówienia stoiska wraz z wyliczoną kwotą i danymi umowy, pozycji cennika oraz wykonawcy; metoda fabryczna `from(encja)` | `record`, wywołanie polimorficznego `obliczKwote()` |
| `ZamowienieStoiskaService` | CRUD zamówień stoisk; weryfikuje reguły wykonawcy względem `TypStoiska`; w jednej transakcji tworzy, przelicza lub usuwa powiązaną `Naleznosc` i blokuje zmiany po jej opłaceniu | `@Service`, `@Transactional`, koordynacja niezmienników między encjami |
| `ZamowienieStoiskaController` | REST CRUD pod `/api/zamowienia-stoisk`; walidacja wejścia (`@Valid`), kody 200/201/204 | `@RestController` |
| `NaleznoscResponse` | dane wyjściowe należności powiązanej z zamówieniem (`zamowienieId`, `numerZamowienia`, kwota, termin, status, data opłaty) | `record`, odwołanie do typu bazowego `Zamowienie` |
| `ZmianaTerminuRequest` | dane wejściowe `PATCH /api/naleznosci/{id}/termin` z walidacją nowej daty | `record`, Bean Validation |
| `NaleznoscService` | odczyt należności (z opcjonalnym filtrem po `StatusNaleznosci`), oznaczanie jako opłacone (`oplac`) oraz zmiana terminu płatności (`zmienTermin`) z blokadą modyfikacji opłaconych pozycji | `@Service`, `@Transactional` |
| `NaleznoscController` | REST pod `/api/naleznosci`: `GET`, `GET /{id}`, `PATCH /{id}/oplac`, `PATCH /{id}/termin` | `@RestController` |
| `UmowaRaportDto` | wiersz raportu umów (`numerUmowy`, `klient`, `powierzchniaM2`, `kwota`); metoda `opis()` buduje zdanie podsumowania z polskim formatowaniem liczb | `record`, metody formatujące |
| `RaportService` | buduje zestawienie wszystkich umów (`raportUmow()`): sumuje powierzchnię zamówień stoisk oraz kwoty zamówień wyliczone polimorficznie przez `Zamowienie.obliczKwote()` (0 dla umów bez zamówień) | `@Service`, polimorfizm, pattern matching `instanceof` |
| `RaportApiController` | udostępnia raport umów w formacie JSON pod `GET /api/raporty/umowy` | `@RestController` |
| `RaportWebController` | renderuje widok HTML raportu pod `GET /raport/umowy` (szablon Thymeleaf `raport/umowy.html` z tabelą, wierszem sumy i zdaniami z `opis()`) | `@Controller`, Thymeleaf |

**Realizacja pełnego cyklu CRUD dla należności:** należności nie mają w REST API osobnych endpointów `POST` ani `DELETE`, ponieważ w dziedzinie targów należność jest ściśle związana relacją 1:1 z zamówieniem i nie może istnieć samodzielnie. Operacje cyklu życia są rozdzielone zgodnie z regułami biznesowymi:
- **Create** — wykonywane automatycznie w tej samej transakcji co utworzenie zamówienia (`ZamowienieStoiskaService.create` / `createWithNumer`), z kwotą wyliczoną z `zamowienie.obliczKwote()`, terminem `dataZlozenia + 14 dni` i statusem `NIEOPLACONA`. Zapobiega to powstawaniu zamówień bez rozliczenia lub należności z ręcznie wpisaną, niespójną kwotą.
- **Read** — `GET /api/naleznosci` (z opcjonalnym filtrem `?status=`) oraz `GET /api/naleznosci/{id}` w `NaleznoscController` → `NaleznoscService`.
- **Update** — operacje domenowe `PATCH /api/naleznosci/{id}/oplac` (ustawia status `OPLACONA` i `dataOplaty` na bieżącą datę) oraz `PATCH /api/naleznosci/{id}/termin`, a także automatyczne przeliczenie kwoty przy edycji nieopłaconego zamówienia (`ZamowienieStoiskaService.update`).
- **Delete** — wykonywane automatycznie przy usunięciu zamówienia (`ZamowienieStoiskaService.delete`) wyłącznie wtedy, gdy należność jest `NIEOPLACONA`; opłacona należność stanowi dowód rozliczenia i blokuje usunięcie oraz edycję zamówienia kodem `409`.

### Osoba D: eksport i import CSV oraz dane przykładowe (etap 2D)

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `CsvMapper<T>` | kontrakt mapowania obiektu na wiersz CSV i z powrotem (`nazwaZbioru`, `naglowki`, `doWiersza`, `zWiersza`) | interfejs generyczny, wzorzec Strategy |
| `CsvZbior<T>` | rozszerzenie `CsvMapper<T>` o operacje synchronizacji z bazą (`kolejnoscImportu`, `pobierzDoEksportu`, `zapiszLubAktualizuj`) | dziedziczenie interfejsów, polimorfizm |
| `CsvWiersz<T>` | wiąże zdeserializowany rekord `T` z numerem wiersza w pliku źródłowym | `record`, typ generyczny |
| `CsvImportException` | wyjątek niekontrolowany zgłaszany przy błędzie parsowania lub walidacji wiersza (`plik <nazwa>, wiersz <N>: <przyczyna>`); wycofuje transakcję | `extends RuntimeException` |
| `CsvService` | generyczny zapis i odczyt plików/strumieni CSV na Apache Commons CSV (separator `;`, UTF-8 z BOM przy eksporcie, tolerowanie BOM przy imporcie, kontrola nagłówków) | metody generyczne `<T>`, współpraca ze strategią `CsvMapper<T>` |
| `CsvPola` | pomocnicze parsowanie wymaganych i opcjonalnych kolumn, dat ISO, kwot `BigDecimal`, enumów oraz walidacja Bean Validation (`Validator`) | klasa narzędziowa pakietowa |
| `BiuroCsvMapper`, `KlientCsvMapper`, `DostawcaCsvMapper` | mapowanie i upsert firm po kluczu biznesowym `nip` przez serwisy modułu `firma` (`BiuroTargowService`, `FirmaKlientService`, `DostawcaUslugService`) | implementacja `CsvZbior<T>`, zagnieżdżone rekordy wierszy |
| `CennikCsvMapper`, `TargiCsvMapper`, `UmowaCsvMapper` | mapowanie i upsert cennika po `(typStoiska, strefa)`, targów po `nazwa` (`nipBiura`, kontrola `dataOd <= dataDo`) oraz umów po `numer` (zachowanie numeru z pliku, kontrola zgodności biura targów) | implementacja `CsvZbior<T>`, walidacja reguł domenowych |
| `ZamowienieStoiskaCsvMapper` | mapowanie i upsert zamówień stoisk po `numer` (klucze `numerUmowy`, `typStoiska`, `strefa`, opcjonalny `nipWykonawcy`); deleguje do `ZamowienieStoiskaService`, więc tworzy lub przelicza należności tak jak API | implementacja `CsvZbior<T>` |
| `NaleznoscCsvMapper` | mapowanie i aktualizacja istniejących należności po `numerZamowienia` (termin, status, data opłaty; nieznany numer zamówienia lub niespójna data opłaty → błąd) | implementacja `CsvZbior<T>` |
| `CsvImportWynik`, `CsvEksportWszystkoResponse` | DTO wyniku importu (`zbior`, `dodane`, `zaktualizowane`) oraz zbiorczego eksportu do katalogu `./export/` | `record` |
| `CsvSynchronizacjaService` | wykrywa wszystkie zarejestrowane implementacje `CsvZbior<?>` i realizuje transakcyjny eksport oraz import pojedynczego zbioru lub wszystkich zbiorów w kolejności zależności (`@Transactional` — błąd w dowolnym wierszu cofa całość) | `@Service`, wstrzykiwanie kolekcji strategii `List<CsvZbior<?>>` |
| `CsvController` | endpointy REST pod `/api/csv`: `GET /{zbior}` (`attachment`), `POST /{zbior}` (multipart), `POST /eksport-wszystko`, `POST /import-wszystko`; mapuje `CsvImportException` na `400` | `@RestController`, `@ExceptionHandler` |
| `SeedDataRunner` | ładuje przy starcie dane przykładowe z `classpath:seed/*.csv`, wyłącznie gdy w bazie nie ma żadnej firmy (`FirmaRepository.count() == 0`) i gdy `targi.seed.enabled` nie jest wyłączone | `ApplicationRunner`, `@ConditionalOnProperty` |

Zastosowanie wzorca Strategy (`CsvZbior<T>` wstrzykiwane jako `List<CsvZbior<?>>` do `CsvSynchronizacjaService`) sprawia, że rozszerzenie systemu o nowe zbiory w kamieniu `m2` (np. wyposażenie, usługi) sprowadza się do dodania nowej klasy mappera bez modyfikacji `CsvService`, `CsvSynchronizacjaService` ani `CsvController`.

### Szymon: strona główna (etap 3)

#### `StronaGlownaController` (pakiet `common`)
- obsługuje `GET /` i zwraca szablon `templates/index.html`; nie ma logiki ani zależności od serwisów.
- strona zawiera linki do raportu umów (HTML i JSON), Swagger UI, konsoli H2, pobierania ośmiu zbiorów CSV
  (`/api/csv/{zbior}`) oraz list zasobów REST; adresy budowane są przez `th:href="@{...}"`, więc działają także
  przy zmienionej ścieżce kontekstu.

### Szymon: panel użytkownika (frontend)

Panel to statyczna strona obsługiwana pod `GET /app.html`. Nie wymaga zmian w backendzie: korzysta wyłącznie
z istniejącego REST API (`/api/...`), więc pokazuje to, co zwraca backend, razem z jego walidacją i regułami.

#### Pliki (`src/main/resources/static`)
- `app.html`: szkielet strony (zakładki, komunikat, filtry, tabela, formularz).
- `app.css`: prosty wygląd.
- `app.js`: cała logika panelu.

#### Budowa `app.js`
- tablica `ZASOBY` opisuje każdy z ośmiu zasobów (klienci, biura, dostawcy, cennik, targi, umowy, zamówienia stoisk,
  należności): adres API, kolumny tabeli, pola formularza, filtry i przejścia do powiązanych danych; reszta kodu
  jest wspólna dla wszystkich zasobów.
- `api(metoda, sciezka, cialo)` wysyła żądanie `fetch`; odpowiedź błędu (`status`, `komunikat`, `szczegoly`)
  zamienia na wyjątek `BladApi`, który panel pokazuje jako komunikat nad tabelą (np. `409` przy usuwaniu klienta
  mającego umowy albo lista pól z błędami walidacji przy `400`).
- formularz dodawania i edycji (`POST` / `PUT`) budowany jest z opisu pól; pola powiązań (klient, biuro, targi,
  umowa, pozycja cennika, wykonawca) są listami rozwijanymi wypełnianymi z API, dzięki czemu nowe rekordy
  zawsze wskazują istniejące dane.
- filtry zawężają tabelę po powiązaniach (np. zamówienia danego wykonawcy lub umowy), a przyciski przejść
  (np. „Zamówienia” przy dostawcy, „Umowy” przy kliencie) otwierają powiązaną zakładkę z ustawionym filtrem.
  Tabele z kwotami i powierzchnią mają w stopce sumę widocznych wierszy.
- należności są tylko do odczytu, bo powstają razem z zamówieniem; panel pozwala je opłacić (`PATCH /oplac`)
  i zmienić termin płatności (`PATCH /termin`).
- zawartość strony budowana jest przez `createElement` i `textContent`, więc dane z bazy nie są wstawiane jako HTML.

Ograniczenia: filtrowanie odbywa się w przeglądarce na pobranej liście, a wartości enumów (typ stoiska, strefa,
rodzaj usługi, status należności) są wpisane w `app.js` i trzeba je zmienić tam, jeśli zmienią się w backendzie.

### Osoba A: role, przełączanie użytkownika i uprawnienia (m2, etap 2A)

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `AutoryzacjaInterceptor` | odczytuje nagłówki `X-Rola` i `X-Dostawca-Id` przed obsługą `/api/**`; brak `X-Rola` oznacza rolę domyślną `BIURO`, nieznana rola lub błędny/brakujący `X-Dostawca-Id` → `400`, nieistniejący dostawca (`DostawcaUslugRepository.existsById`) → `404`; czyści `ThreadLocal` w `preHandle` i `afterCompletion` | `HandlerInterceptor` |
| `WebMvcConfig` | rejestruje `AutoryzacjaInterceptor` dla `/api/**` z wyłączeniem `/api/auth/uzytkownicy`; wstrzykuje `ObjectProvider` na `AktualnyUzytkownik` i `DostawcaUslugRepository`, aby zachować niezależność istniejących testów `@WebMvcTest` | `@Configuration`, `WebMvcConfigurer`, `ObjectProvider` |
| `ProfilUzytkownikaDto` | opis profilu użytkownika do przełączania ról w UI (`rola`, `dostawcaId`, `etykieta`, `rodzajUslugi`); metody fabryczne `biuro()`, `ksiegowosc()`, `dostawca(DostawcaUslug)` | `record` |
| `AuthService` | buduje listę dostępnych profili (Biuro targów, Księgowość oraz dostawcy z bazy posortowani alfabetycznie po nazwie) i zwraca aktywny profil na podstawie `AktualnyUzytkownik` | `@Service`, `@Transactional(readOnly = true)` |
| `AuthController` | udostępnia `GET /api/auth/uzytkownicy` (lista profili) oraz `GET /api/auth/ja` (aktywny profil z nagłówków) | `@RestController` |
| `OpenApiConfig` | konfiguruje metadane OpenAPI (`2.0`) i rejestruje opcjonalne nagłówki `X-Rola` oraz `X-Dostawca-Id` na operacjach w Swagger UI (pomija `/api/auth/uzytkownicy`, bez duplikacji parametrów) | `@Configuration`, `OpenAPI`, `OperationCustomizer` |

**Decyzje projektowe:**
- Brak nagłówka `X-Rola` oznacza domyślnie `BIURO` — zachowuje to pełną kompatybilność wsteczną z klientami i testami z kamienia m1.
- Endpoint `/api/auth/uzytkownicy` jest wyłączony z interceptora, dzięki czemu użytkownik może zawsze pobrać listę profili i przełączyć rolę, nawet jeśli w przeglądarce został nieaktualny nagłówek `X-Dostawca-Id`.
- Rola `KSIEGOWOSC` ma prawo zarówno do odczytu należności, jak i do ich rozliczania (`oplac`, `zmienTermin`), ponieważ w modelu biznesowym targów dział księgowości ewidencjonuje wpłaty i uzgadnia terminy płatności (nie może jednak tworzyć ani edytować umów, cenników i zamówień).

#### Macierz uprawnień (m2)

| Zasób | `BIURO` | `KSIEGOWOSC` | `DOSTAWCA` (`id = D`) |
| --- | --- | --- | --- |
| `/api/auth/**` | odczyt | odczyt | odczyt |
| Firmy (`/api/klienci`, `/api/biura`, `/api/dostawcy`), Cennik (`/api/cennik`), Targi (`/api/targi`), Umowy (`/api/umowy`) | pełny CRUD | tylko odczyt (`GET`) | tylko odczyt (`GET`) |
| Zamówienia stoisk (`/api/zamowienia-stoisk`) | pełny CRUD (wszystkie) | tylko odczyt (wszystkie) | tylko odczyt **własnych** (`wykonawcaId = D`); cudze/nieprzypisane → `403` |
| Należności (`/api/naleznosci`) | odczyt + `oplac` + `termin` | odczyt + `oplac` + `termin` | brak dostępu (`403`) |
| Raport umów (`/api/raporty/umowy`) | pełny odczyt | pełny odczyt | brak dostępu (`403`) |
| Eksport / Import CSV (`/api/csv/**`) | pełny dostęp | brak dostępu (`403`) | brak dostępu (`403`) |

### Osoba B: dostawcy usług dodatkowych i cennik usług (m2, etap 2B)

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `PozycjaCennikaUslugRequest` | dane wejściowe pozycji cennika usług (`kod` max 40, `nazwa`, `rodzajUslugi`, `jednostka`, `cenaJednostkowa > 0`, `wymagaZabudowyOrganizatora`, `wymagaSzczegolow`, `opisWymaganychSzczegolow` max 255) | `record`, Bean Validation |
| `PozycjaCennikaUslugResponse` | odpowiedź API z kompletem pól pozycji cennika; metoda fabryczna `from(PozycjaCennikaUslug)` odwzorowuje encję w granicach transakcji serwisu | `record`, metoda fabryczna |
| `PozycjaCennikaUslugService` | logika cennika usług dodatkowych: filtrowanie (`findAll(RodzajUslugi, Boolean)`), odczyt po id (`404`), tworzenie i aktualizacja z unikalnym `kod` (`409`) oraz normalizacją ceny do skali 2 `HALF_UP`, usuwanie z blokadą pozycji użytej w zamówieniu usługi (`409`); zapis wymaga roli `BIURO` | `@Service`, `@Transactional`, `UprawnieniaService`, `BigDecimal` |
| `PozycjaCennikaUslugController` | REST CRUD pod `/api/cennik-uslug`: `GET` z opcjonalnymi filtrami `?rodzajUslugi=` i `?wymagaZabudowy=`, `GET /{id}`, `POST` (`201`), `PUT /{id}`, `DELETE /{id}` (`204`) | `@RestController`, `@Valid`, `@RequestParam` |
| `DostawcaUslugService` (rozszerzenie z m1) | przeciążone `findAll(RodzajUslugi)` filtrujące dostawców po rodzaju usługi oraz rozszerzona reguła `sprawdzCzyMoznaUsunac` o sprawdzenie `ZamowienieUslugiRepository.existsByWykonawcaId` (`409`) | dziedziczenie po `AbstractFirmaService`, przeciążenie metody |
| `DostawcaUslugController` (rozszerzenie z m1) | `GET /api/dostawcy` przyjmuje opcjonalny `?rodzajUslugi=`; brak parametru zachowuje dotychczasowe zachowanie z m1 | `@RequestParam(required = false)` |

**Decyzje projektowe:**
- Filtr dostawców zrealizowany jako przeciążenie `findAll(RodzajUslugi)` w `DostawcaUslugService`, a nie przez zmianę generycznego `AbstractFirmaService` — dzięki temu `FirmaKlientService` i `BiuroTargowService` pozostają nietknięte, a `GET /api/dostawcy` bez parametru działa dokładnie jak w m1.
- W `PozycjaCennikaUslugService.findAll` pierwszy z podanych filtrów trafia do zapytania pochodnego repozytorium (`findByRodzajUslugi` albo `findByWymagaZabudowyOrganizatora`), a drugi jest dokładany strumieniem; wynik zawsze sortowany po `id`, żeby kolejność była identyczna niezależnie od wybranego wariantu zapytania.
- `normalizujCene` powiela regułę z `PozycjaCennikaService` (skala 2, `RoundingMode.HALF_UP`, `409` dla wartości niedodatniej), aby oba cenniki liczyły grosze w ten sam sposób.
- Cennik usług podlega tej samej regule z macierzy uprawnień co pozostałe słowniki: odczyt dla wszystkich ról, zapis wyłącznie dla `BIURO` (`UprawnieniaService.wymagajBiura` w `create`, `update`, `delete`).
- Osobne komunikaty `409` przy usuwaniu dostawcy („zamówienia stoiska" vs „zamówienia usługi dodatkowej") pozwalają od razu rozpoznać, które powiązanie blokuje operację.

### Osoba C: zamówienia usług dodatkowych i zbiorczy widok zamówień (m2, etap 2C)

| Klasa | Odpowiedzialność i powiązania | Mechanizmy |
| --- | --- | --- |
| `ZamowienieUslugiRequest` | dane wejściowe zamówienia usługi (`dataZlozenia`, `umowaId`, `pozycjaCennikaUslugId`, `ilosc > 0`, `wykonawcaId`, opcjonalne `szczegoly` max 1000) | `record`, Bean Validation |
| `ZamowienieUslugiResponse` | odpowiedź API z danymi umowy, pozycji cennika (kod, nazwa, rodzaj, jednostka, cena jednostkowa), wykonawcy oraz kwotą z `obliczKwote()`; metoda fabryczna `from(ZamowienieUslugi)` | `record`, metoda fabryczna, polimorfizm (`obliczKwote`) |
| `ZamowienieUslugiService` | logika zamówień usług dodatkowych: `findAll(umowaId)`, `findById`, `create`, `createWithNumer`, `update`, `delete`; reguły domenowe, cykl życia należności i kontrola dostępu | `@Service`, `@Transactional`, `UprawnieniaService`, `NumerZamowieniaGenerator` |
| `ZamowienieUslugiController` | REST CRUD pod `/api/zamowienia-uslug`: `GET` z opcjonalnym `?umowaId=`, `GET /{id}`, `POST` (`201`), `PUT /{id}`, `DELETE /{id}` (`204`) | `@RestController`, `@Valid`, `@RequestParam` |
| `ZamowienieZbiorczeResponse` | wspólna reprezentacja zamówienia dowolnego typu (`typ` = `STOISKO` albo `USLUGA`, opis, klient, wykonawca, kwota, status należności) | `record` |
| `ZamowienieZbiorczeService` | łączy zamówienia stoisk i usług w jedną listę (`findAll(umowaId)`), rozpoznaje typ przez `instanceof`, kwotę liczy polimorficznym `obliczKwote()`, filtruje wynik według roli i dołącza status należności | `@Service`, `@Transactional(readOnly = true)`, polimorfizm, `instanceof` ze wzorcem |
| `ZamowienieZbiorczeController` | `GET /api/zamowienia` z opcjonalnym `?umowaId=` | `@RestController`, `@RequestParam` |

**Reguły domenowe zamówienia usługi** (sprawdzane w tej kolejności, przy braku obiektu `404`, przy naruszeniu `409`):
- umowa musi zawierać zamówienie stoiska (`ZamowienieStoiskaRepository.existsByUmowaId`),
- pozycja z flagą `wymagaZabudowyOrganizatora` wymaga w umowie stoiska zabudowanego przez organizatora (`existsByUmowaIdAndPozycjaCennikaTypStoiska`),
- rodzaj usługi wykonawcy musi być zgodny z rodzajem pozycji cennika,
- dla jednostek całkowitych (wszystkie poza `M` i `M2`, `JednostkaMiary.czyWymagaCalkowitej`) ilość nie może mieć części ułamkowej,
- ilość jest normalizowana do skali 2 (`HALF_UP`) i po zaokrągleniu musi być większa od 0,
- pozycja z flagą `wymagaSzczegolow` wymaga niepustych szczegółów; komunikat błędu zawiera podpowiedź z `opisWymaganychSzczegolow`.

**Decyzje projektowe:**
- Cykl życia należności jest taki sam jak przy zamówieniach stoisk: `create` tworzy należność `NIEOPLACONA` z terminem 14 dni od daty złożenia i kwotą z `obliczKwote()`, `update` przelicza kwotę nieopłaconej należności, `delete` usuwa należność razem z zamówieniem, a należność `OPLACONA` blokuje zmianę i usunięcie (`409`).
- W `create` walidacja poprzedza generowanie numeru, więc nieudane żądanie nie zużywa numeru z `NumerZamowieniaGenerator`.
- Zapis (`create`, `createWithNumer`, `update`, `delete`) wymaga roli `BIURO`; `findAll` dla roli `DOSTAWCA` zwraca wyłącznie jego zamówienia, a `findById` cudzego zamówienia kończy się `403` (`wymagajOdczytuZamowienia`).
- Widok zbiorczy rozpoznaje typ zamówienia przez `instanceof`, a nie przez nowe metody w encjach, żeby nie zmieniać klas z modelu domeny innych osób; nowy podtyp zamówienia bez obsługi zgłasza `IllegalStateException`.
- Statusy należności w widoku zbiorczym pobierane są jednym zapytaniem (`NaleznoscRepository.findAll`) zamiast osobnego zapytania na każde zamówienie; dla roli `DOSTAWCA` należności nie są odczytywane, a `statusNaleznosci` ma wartość `null` (zgodnie z macierzą uprawnień).

## Realizacja funkcji m1

| Funkcja m1 | Klasy i metody |
| --- | --- |
| CRUD firm-klientów (`/api/klienci`) | `FirmaKlientController` → `FirmaKlientService` (`findAll`, `findById`, `create`, `update`, `delete` z `AbstractFirmaService`) → `FirmaKlientRepository` |
| CRUD biur targów (`/api/biura`) | `BiuroTargowController` → `BiuroTargowService` → `BiuroTargowRepository` |
| CRUD dostawców usług (`/api/dostawcy`) | `DostawcaUslugController` → `DostawcaUslugService` → `DostawcaUslugRepository` |
| Unikalny NIP w całej hierarchii firm | `AbstractFirmaService.create` (`FirmaRepository.existsByNip`), `AbstractFirmaService.update` (`FirmaRepository.existsByNipAndIdNot`), ograniczenie `UNIQUE` na `firma.nip` |
| Blokada usuwania firm z powiązaniami | `FirmaKlientService.sprawdzCzyMoznaUsunac`, `BiuroTargowService.sprawdzCzyMoznaUsunac`, `DostawcaUslugService.sprawdzCzyMoznaUsunac` |
| CRUD cennika powierzchni (`/api/cennik`) | `PozycjaCennikaController` → `PozycjaCennikaService` (`findAll`, `findById`, `create`, `update`, `delete`) → `PozycjaCennikaRepository`, `ZamowienieStoiskaRepository.existsByPozycjaCennikaId` |
| CRUD targów (`/api/targi`) z walidacją zakresu dat | `TargiController` → `TargiRequest.isZakresDatPoprawny` → `TargiService` (`findAll`, `findById`, `create`, `update`, `delete`) → `TargiRepository`, `BiuroTargowRepository` |
| CRUD umów (`/api/umowy`) i automatyczna numeracja (`UM/{rok}/{NNNN}`) | `UmowaController` → `UmowaService` (`findAll`, `findById`, `create`, `update`, `delete`) → `NumerUmowyGenerator.nastepnyNumer`, `UmowaRepository`, `ZamowienieRepository.existsByUmowaId` |
| CRUD zamówień stoisk (`/api/zamowienia-stoisk`) | `ZamowienieStoiskaController` → `ZamowienieStoiskaService` (`findAll`, `findById`, `create`, `update`, `delete`) → `ZamowienieStoiskaRepository` |
| Automatyczna numeracja zamówień (`ZAM/{rok}/{NNNN}`) | `NumerZamowieniaGenerator.nastepnyNumer` → `ZamowienieRepository.findByNumerStartingWith` |
| Reguły wykonawcy zabudowy stoiska | `ZamowienieStoiskaService.zweryfikujWykonawce` (wymagany dostawca `ZABUDOWA` dla stoiska zabudowanego, zakaz wykonawcy dla własnej zabudowy) |
| Cykl życia i obsługa należności (`/api/naleznosci`) | tworzenie/przeliczanie/usuwanie w `ZamowienieStoiskaService`; odczyt, opłacenie i zmiana terminu w `NaleznoscController` → `NaleznoscService` (`findAll`, `findById`, `oplac`, `zmienTermin`) → `NaleznoscRepository` |
| Strona główna z linkami do raportu, Swaggera, H2 i plików CSV (`/`) | `StronaGlownaController` (`templates/index.html`) |
| Wprowadzanie, odczyt, aktualizacja i usuwanie danych z poziomu przeglądarki (`/app.html`) | `static/app.html`, `static/app.js`, `static/app.css` → istniejące kontrolery `/api/...` |
| Raport umów na m² — JSON i strona HTML (`/api/raporty/umowy`, `/raport/umowy`) | `RaportApiController`, `RaportWebController` (`templates/raport/umowy.html`) → `RaportService.raportUmow` → `UmowaRaportDto.opis` |
| Eksport i import pojedynczego zbioru CSV (`GET/POST /api/csv/{zbior}`) | `CsvController` → `CsvSynchronizacjaService` (`eksportujZbior`, `importujZbior`) → `CsvService` + odpowiednia strategia `CsvZbior<T>` |
| Zbiorczy eksport i import wszystkich zbiorów (`POST /api/csv/eksport-wszystko`, `POST /api/csv/import-wszystko`) | `CsvController` → `CsvSynchronizacjaService` (`eksportujWszystko`, `importujWszystko`) z wycofaniem całej transakcji przy błędzie wiersza |
| Ładowanie danych przykładowych przy pierwszym starcie | `SeedDataRunner.run` (`zaladujJesliPustaBaza`) → `CsvSynchronizacjaService.importujWszystkoZeZrodla` (`src/main/resources/seed/*.csv`) |

## Realizacja funkcji m2

| Funkcja m2 | Klasy i metody |
| --- | --- |
| Przełączanie profilu użytkownika i odczyt bieżącej roli (`/api/auth/uzytkownicy`, `/api/auth/ja`) | `AuthController` → `AuthService` (`dostepneProfile`, `aktualnyProfil`) → `ProfilUzytkownikaDto`, `DostawcaUslugRepository` |
| Identyfikacja roli przez nagłówki HTTP i dokumentacja w Swagger UI (`X-Rola`, `X-Dostawca-Id`) | `WebMvcConfig.addInterceptors` → `AutoryzacjaInterceptor` (`preHandle`, `afterCompletion`) → `AktualnyUzytkownik`; `OpenApiConfig.naglowkiAutoryzacjiCustomizer` |
| Ograniczenie zapisu firm, cennika stoisk, targów, umów i zamówień stoisk do roli `BIURO` | `UprawnieniaService.wymagajBiura` w `AbstractFirmaService`, `PozycjaCennikaService`, `TargiService`, `UmowaService`, `ZamowienieStoiskaService` |
| Filtrowanie zamówień stoisk dla dostawcy i blokada dostępu do cudzych (`403`) | `ZamowienieStoiskaService.findAll` (`findByWykonawcaId`), `ZamowienieStoiskaService.findById` → `UprawnieniaService.wymagajOdczytuZamowienia` |
| Dostęp do należności i raportu umów wyłącznie dla `BIURO` i `KSIEGOWOSC` (`403` dla `DOSTAWCA`) | `UprawnieniaService.wymagajBiuraLubKsiegowosci` w `NaleznoscService` (`findAll`, `findById`, `oplac`, `zmienTermin`) i `RaportService.raportUmow` |
| Ograniczenie eksportu i importu CSV (`/api/csv/**`) wyłącznie do roli `BIURO` | `CsvController` (`pobierzZbior`, `wgrajZbior`, `eksportujWszystko`, `importujWszystko`) → `UprawnieniaService.wymagajBiura` |
| Filtrowanie dostawców po rodzaju usługi (`GET /api/dostawcy?rodzajUslugi=`) | `DostawcaUslugController.findAll` → `DostawcaUslugService.findAll(RodzajUslugi)` → `DostawcaUslugRepository.findByRodzajUslugi` |
| Blokada usunięcia dostawcy będącego wykonawcą usługi dodatkowej | `DostawcaUslugService.sprawdzCzyMoznaUsunac` → `ZamowienieUslugiRepository.existsByWykonawcaId` |
| CRUD cennika usług dodatkowych (`/api/cennik-uslug`) z filtrami `?rodzajUslugi=` i `?wymagaZabudowy=` | `PozycjaCennikaUslugController` → `PozycjaCennikaUslugService` (`findAll`, `findById`, `create`, `update`, `delete`) → `PozycjaCennikaUslugRepository` |
| Unikalny kod pozycji cennika usług i cena w skali 2 (`HALF_UP`) | `PozycjaCennikaUslugService.create`, `update` (`PozycjaCennikaUslugRepository.findByKod`, `normalizujCene`) |
| Blokada usunięcia pozycji cennika usług użytej w zamówieniu usługi | `PozycjaCennikaUslugService.delete` → `ZamowienieUslugiRepository.existsByPozycjaCennikaUslugId` |
| Ograniczenie zapisu cennika usług dodatkowych do roli `BIURO` | `PozycjaCennikaUslugService` (`create`, `update`, `delete`) → `UprawnieniaService.wymagajBiura` |
| CRUD zamówień usług dodatkowych (`/api/zamowienia-uslug`) | `ZamowienieUslugiController` → `ZamowienieUslugiService` (`findAll`, `findById`, `create`, `createWithNumer`, `update`, `delete`) → `ZamowienieUslugiRepository` |
| Warunki zamówienia usługi: stoisko w umowie, stoisko zabudowane przez organizatora, zgodność rodzaju wykonawcy | `ZamowienieUslugiService.zweryfikuj` → `ZamowienieStoiskaRepository.existsByUmowaId`, `existsByUmowaIdAndPozycjaCennikaTypStoiska` |
| Ilość całkowita dla jednostek niemierzalnych w ułamkach, skala 2 i wymagane szczegóły | `ZamowienieUslugiService.zweryfikuj` → `JednostkaMiary.czyWymagaCalkowitej`, `PozycjaCennikaUslug.isWymagaSzczegolow` |
| Należność zamówienia usługi: utworzenie, przeliczenie, usunięcie i blokada dla opłaconej | `ZamowienieUslugiService` (`create`, `update`, `delete`) → `NaleznoscRepository`, `Naleznosc.setKwota` |
| Ograniczenie zapisu zamówień usług do `BIURO` oraz filtrowanie i dostęp dla `DOSTAWCA` | `ZamowienieUslugiService` → `UprawnieniaService.wymagajBiura`, `wymagajOdczytuZamowienia`, `findByWykonawcaId` |
| Zbiorczy widok zamówień stoisk i usług (`GET /api/zamowienia`) z filtrem po umowie i rolą | `ZamowienieZbiorczeController` → `ZamowienieZbiorczeService.findAll` → `ZamowienieRepository`, `NaleznoscRepository`, `UprawnieniaService.czyWidziZamowienie` |

## Schemat bazy

Tabele generuje Hibernate z encji. Klucze obce wskazują tabelę docelową.

| Tabela | Kolumny | Ograniczenia |
| --- | --- | --- |
| `firma` | `id`, `nazwa`, `nip`, `ulica`, `kod_pocztowy`, `miasto`, `przedstawiciel`, `email` | `nip` UNIQUE |
| `firma_klient` | `id` → `firma`, `branza` | |
| `biuro_targow` | `id` → `firma` | |
| `dostawca_uslug` | `id` → `firma`, `rodzaj_uslugi` | |
| `pozycja_cennika` | `id`, `typ_stoiska`, `strefa`, `cena_za_m2` | (`typ_stoiska`, `strefa`) UNIQUE |
| `pozycja_cennika_uslug` | `id`, `kod`, `nazwa`, `rodzaj_uslugi`, `jednostka`, `cena_jednostkowa`, `wymaga_zabudowy_organizatora`, `wymaga_szczegolow`, `opis_wymaganych_szczegolow` | `kod` UNIQUE |
| `targi` | `id`, `nazwa`, `data_od`, `data_do`, `biuro_id` → `biuro_targow` | `nazwa` UNIQUE |
| `umowa` | `id`, `numer`, `data_zawarcia`, `klient_id` → `firma_klient`, `biuro_id` → `biuro_targow`, `targi_id` → `targi` | `numer` UNIQUE |
| `zamowienie` | `id`, `numer`, `data_zlozenia`, `umowa_id` → `umowa` | `numer` UNIQUE |
| `zamowienie_stoiska` | `id` → `zamowienie`, `powierzchnia_m2`, `pozycja_cennika_id` → `pozycja_cennika`, `wykonawca_id` → `dostawca_uslug` (NULL dozwolony) | |
| `zamowienie_uslugi` | `id` → `zamowienie`, `ilosc`, `szczegoly` (NULL dozwolony), `pozycja_cennika_uslug_id` → `pozycja_cennika_uslug`, `wykonawca_id` → `dostawca_uslug` | |
| `naleznosc` | `id`, `kwota`, `termin_platnosci`, `status`, `data_oplaty`, `zamowienie_id` → `zamowienie` | `zamowienie_id` UNIQUE |

Na H2 Hibernate tworzy też pomocnicze tabele `HT_…` i `HTE_…` dla hierarchii `JOINED`. Używa ich przy
masowych operacjach `UPDATE` i `DELETE` na wielu tabelach naraz. Nie przechowują danych domenowych.
