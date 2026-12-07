# Opisy commitów
Szczegółowy opis każdego commita: co zmienia, w których plikach i dlaczego.
Wpisy są pogrupowane według gałęzi i etapu, w kolejności commitów.

## Gałąź `m1`

### Etap 0: konfiguracja projektu

#### `chore(build): configure dependencies, Java 25 and database profiles`

- `build.gradle`: podniesienie wersji Javy z 21 do 25 (`options.release`), zgodnie z decyzją zespołu.
- `build.gradle`: nowe zależności:
  - `spring-boot-starter-thymeleaf` (strony HTML raportu),
  - `springdoc-openapi-starter-webmvc-ui` 3.2.1 (Swagger UI; wersja zbudowana na Spring Boot 4.2.0),
  - `commons-csv` 1.14.1 (CSV),
  - sterownik `org.postgresql:postgresql`,
  - `spring-boot-starter-test`.
- `application.properties`: domyślna baza H2 w pliku `./data/targi`, `ddl-auto=update`, `open-in-view=false`
  (mapowanie na DTO w serwisach), konsola H2, ścieżka Swagger UI.
- `application-postgres.properties`: profil `postgres`, który nadpisuje tylko połączenie: PostgreSQL na
  `localhost:5432`, baza, użytkownik i hasło `targi`, konsola H2 wyłączona.
- testowe `application.properties`: H2 w pamięci (`create-drop`), wyłączone dane przykładowe
  (`targi.seed.enabled=false`), żeby testy nie dotykały pliku bazy.
- `.gitignore`: katalogi `data/` (plik bazy H2) i `export/` (eksport CSV).

#### `feat(common): add exceptions and global exception handler with tests`

- `NotFoundException`: wyjątek dla nieistniejącego rekordu (404); konstruktor `(encja, id)` daje jednolity komunikat.
- `BusinessRuleException`: wyjątek dla naruszenia reguły biznesowej (409).
- `ErrorResponse`: `record` z polami `status`, `komunikat`, `szczegoly`, czyli wspólny format błędu API.
- `GlobalExceptionHandler` (`@RestControllerAdvice`): zamienia wyjątki na kody HTTP; błędy walidacji pól
  i niepoprawny JSON dają 400 z listą „pole: komunikat”.
- `GlobalExceptionHandlerTest` (`@WebMvcTest`, 4 przypadki): 404, 409, 400 dla walidacji i 400 dla błędnego JSON-a,
  sprawdzane na małym kontrolerze testowym.

#### `docs: add README, documentation, branch and commit log skeletons`

- `README.md`: opis, wymagania (JDK 25), uruchomienie na H2 i na PostgreSQL, adresy, logowanie do konsoli H2.
- `docs/DOKUMENTACJA.md`: sekcje Technologie, Architektura (warstwy, obsługa błędów, profile bazy),
  Klasy (opis pakietu `common`), Realizacja funkcji m1, Schemat bazy.
- `docs/BRANCHES.md`: wiersze `main` i `m1`.
- `docs/COMMITS.md`: opisy commitów etapu 0.

### Etap 1: model domeny

#### `feat(firma): add Firma hierarchy, Adres and repositories`

- `Adres`: obiekt wartości `@Embeddable` (ulica, kod pocztowy w formacie `NN-NNN`, miasto) z `equals`/`hashCode`.
- `Firma`: abstrakcyjna encja z dziedziczeniem `JOINED`; NIP (10 cyfr) unikalny w tabeli `firma`, czyli w całej hierarchii.
- `FirmaKlient` (pole `branza`), `BiuroTargow`, `DostawcaUslug` (pole `rodzajUslugi`) oraz enum `RodzajUslugi`.
- `FirmaRepository.existsByNip` dla całej hierarchii; generyczny `FirmaBaseRepository<T>` z `findByNip`
  i trzy repozytoria typów, które go rozszerzają (przygotowanie pod generyczny serwis z etapu 2A).
- walidacja Bean Validation na encjach (NIP, kod pocztowy, e-mail, pola wymagane), sprawdzana przez Hibernate przy zapisie.
- testy: `FirmaRepositoryTest` (4 przypadki: zapis i odczyt z adresem, duplikat NIP między typami firm,
  `existsByNip` w hierarchii, błędny kod pocztowy).
- `docs/DOKUMENTACJA.md`: opis klas modelu domeny wszystkich pakietów i tabela schematu bazy.
- `docs/COMMITS.md`: opisy commitów etapu 1.

#### `feat(cennik): add PozycjaCennika entity with unique type and zone pair`

- enumy `TypStoiska` i `Strefa`.
- `PozycjaCennika`: cena za m² (`BigDecimal`, > 0, skala 2) i `@UniqueConstraint` na parę (`typ_stoiska`, `strefa`).
- `PozycjaCennikaRepository.findByTypStoiskaAndStrefa`.
- testy: `PozycjaCennikaRepositoryTest` (3 przypadki: duplikat pary, ten sam typ w innej strefie, wyszukiwanie po parze).

#### `feat(targi): add Targi entity and repository`

- `Targi`: unikalna nazwa, `dataOd`, `dataDo`, wymagane `@ManyToOne` do `BiuroTargow`.
- `TargiRepository`: `findByNazwa` i `existsByBiuroId` (potrzebne w 2A do blokady usunięcia biura, które ma targi).

#### `feat(umowa): add Umowa and Zamowienie hierarchy with repositories`

- `Umowa`: unikalny numer, data zawarcia, wymagane relacje do klienta, biura i targów;
  `@OneToMany(mappedBy)` do zamówień bez kaskad, udostępniane tylko do odczytu.
- `Zamowienie`: abstrakcyjna encja (`JOINED`) z metodą abstrakcyjną `obliczKwote()`.
- `ZamowienieStoiska`: powierzchnia, pozycja cennika, opcjonalny wykonawca;
  `obliczKwote()` = powierzchnia × cena za m², skala 2, `HALF_UP`.
- repozytoria: `UmowaRepository` (`findByNumer`, `existsByKlientId`, `existsByBiuroId`),
  `ZamowienieRepository` (`findByNumer`, `existsByUmowaId`),
  `ZamowienieStoiskaRepository` (`existsByPozycjaCennikaId`, `existsByWykonawcaId`).
- testy: `ZamowienieStoiskaTest` (4 przypadki, czysty JUnit: 24 × 600,00 = 14 400,00, powierzchnia ułamkowa,
  zaokrąglenie pół grosza w górę, wywołanie przez typ bazowy).

#### `feat(naleznosc): add Naleznosc entity and repository`

- enum `StatusNaleznosci`.
- `Naleznosc`: kwota, termin, status, opcjonalna data opłaty; `@OneToOne` do `Zamowienie` z unikalnym kluczem obcym.
- `NaleznoscRepository`: `findByZamowienieId`, `findByZamowienieNumer`, `findByStatus`.
- testy: `ModelDomenyTest` (3 przypadki, `@DataJpaTest` na pełnym grafie encji: zapytania o powiązania,
  polimorficzny odczyt zamówienia z kwotą, druga należność dla tego samego zamówienia odrzucona).

## Gałąź `m1-firmy`

### Etap 2A: moduł Firmy

#### `feat(firma): add firm DTOs and generic abstract service`

- `FirmaRepository`: nowa metoda `existsByNipAndIdNot` do kontroli NIP przy aktualizacji.
- `AdresDto`: rekord adresu z walidacją kodu `NN-NNN` oraz mapowaniem `from(Adres)` i `toAdres()`.
- `FirmaRequest`: interfejs wspólnych pól żądań (nazwa, NIP, adres, przedstawiciel, e-mail).
- rekordy `KlientRequest/Response`, `BiuroRequest/Response`, `DostawcaRequest/Response` z walidacją Bean Validation.
- `AbstractFirmaService<T, Q, R>`: wspólny CRUD (wzorzec Template Method); NIP zajęty przez dowolną firmę → 409,
  nieistniejące id → 404.

#### `feat(firma): add firm services with deletion rules`

- `FirmaKlientService`: usunięcie klienta z umowami → 409.
- `BiuroTargowService`: usunięcie biura, które organizuje targi lub ma umowy → 409.
- `DostawcaUslugService`: usunięcie dostawcy przypisanego jako wykonawca zamówienia stoiska → 409.
- testy: `FirmaKlientServiceTest` (7 przypadków: tworzenie, zajęty NIP, nieistniejące id, aktualizacja,
  zajęty NIP przy aktualizacji, usunięcie z umowami i bez), `BiuroTargowServiceTest` (3),
  `DostawcaUslugServiceTest` (3); Mockito.

#### `feat(firma): add REST controllers for clients, offices and suppliers`

- `FirmaKlientController` (`/api/klienci`), `BiuroTargowController` (`/api/biura`),
  `DostawcaUslugController` (`/api/dostawcy`): `GET` lista, `GET /{id}`, `POST` (201), `PUT /{id}`, `DELETE /{id}` (204).
- walidacja wejścia przez `@Valid`; błędy mapuje `GlobalExceptionHandler`.
- testy: `FirmaControllerTest` (`@WebMvcTest`, 3 przypadki: błędny e-mail → 400, poprawny `POST` → 201,
  nieistniejący klient → 404).

#### `docs: document firm module and m1-firmy branch`

- `docs/DOKUMENTACJA.md`: opis klas modułu Firmy i wiersze w tabeli „Realizacja funkcji m1”.
- `docs/BRANCHES.md`: wiersz `m1-firmy`.
- `docs/COMMITS.md`: opisy commitów etapu 2A, poprawka wpisów etapu 1.

## Gałąź `m1-zamowienia-naleznosci`

### Etap 2C: zamówienia stoisk, należności i raport

#### `add order number generator, DTOs and service with test`

- `ZamowienieRepository`: metoda `findByNumerStartingWith` do pobierania zamówień z danego roku.
- `NumerZamowieniaGenerator`: generowanie kolejnych numerów w formacie `ZAM/{rok}/{NNNN}` po najwyższym istniejącym numerze w roku (zachowuje spójność po imporcie CSV z gotowymi numerami).
- `ZamowienieStoiskaRequest`, `ZamowienieStoiskaResponse`: rekordy DTO z walidacją `powierzchniaM2 > 0` i mapowaniem wyliczonej kwoty.
- `ZamowienieStoiskaService`: CRUD zamówień stoisk, weryfikacja wykonawcy (`STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA` wymaga dostawcy `ZABUDOWA`, `POWIERZCHNIA_POD_WLASNA_ZABUDOWE` bez wykonawcy → 409) oraz automatyczne tworzenie, przeliczanie i usuwanie powiązanej należności w jednej transakcji (blokada edycji i usunięcia przy statusie `OPLACONA`).
- testy: `NumerZamowieniaGeneratorTest` (3 przypadki) oraz `ZamowienieServiceTest` (8 przypadków, Mockito).

#### `add REST controller for booth orders with tests`

- `ZamowienieStoiskaController` (`/api/zamowienia-stoisk`): `GET` lista, `GET /{id}`, `POST` (201), `PUT /{id}`, `DELETE /{id}` (204) z walidacją `@Valid`.
- testy: `ZamowienieStoiskaControllerTest` (`@WebMvcTest`, 3 przypadki: `powierzchniaM2 <= 0` → 400, poprawny `POST` → 201, błąd reguły biznesowej → 409).

#### `feat(naleznosc): add receivables service, REST controller and tests`

- `NaleznoscResponse`, `ZmianaTerminuRequest`: rekordy DTO dla odczytu należności i zmiany terminu płatności.
- `NaleznoscService`: odczyt listy z opcjonalnym filtrem po statusie, `oplac` (ustawia status `OPLACONA` i dzisiejszą `dataOplaty`; ponowne opłacenie → 409) oraz `zmienTermin` (blokada zmiany terminu opłaconej należności → 409).
- `NaleznoscController` (`/api/naleznosci`): `GET` (`?status=`), `GET /{id}`, `PATCH /{id}/oplac`, `PATCH /{id}/termin`.
- testy: `NaleznoscServiceTest` (6 przypadków, Mockito) i `NaleznoscControllerTest` (`@WebMvcTest`, 3 przypadki).

#### `feat(raport): add contract summary report API, Thymeleaf view and tests`

- `UmowaRaportDto`: rekord wiersza raportu (`numerUmowy`, `klient`, `powierzchniaM2`, `kwota`) z metodą `opis()` formatującą polskie zdanie podsumowania.
- `RaportService`: zestawienie wszystkich umów z sumą powierzchni zamówień stoisk i polimorficznym `obliczKwote()` (0 dla umów bez zamówień).
- `RaportApiController` (`GET /api/raporty/umowy`, JSON) oraz `RaportWebController` (`GET /raport/umowy`, HTML).
- `src/main/resources/templates/raport/umowy.html`: szablon Thymeleaf z wbudowanym CSS, tabelą umów, wierszem sumy i listą zdań z `opis()`.
- testy: `RaportServiceTest` (4 przypadki) i `RaportControllerTest` (`@WebMvcTest`, 2 przypadki: JSON oraz renderowanie HTML).

#### `docs: document orders, receivables, report and m1-zamowienia-naleznosci branch`

- `docs/DOKUMENTACJA.md`: sekcja Osoby C z opisem klas etapu 2C, uzasadnieniem cyklu CRUD dla należności oraz wpisami w tabeli „Realizacja funkcji m1”.
- `docs/BRANCHES.md`: wiersz gałęzi `m1-zamowienia-naleznosci`.
- `docs/COMMITS.md`: szczegółowe opisy commitów etapu 2C.
