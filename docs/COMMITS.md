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

### Integracja gałęzi roboczych

#### `docs: update README with report endpoints and seed info`

- `README.md`: przepisany po scaleniu gałęzi `m1-firmy`, `m1-zamowienia-naleznosci` i `m1-csv`.
- dodane adresy raportu umów: strona HTML `/raport/umowy` i JSON `/api/raporty/umowy`; Swagger UI opisany jako REST API i CSV.
- dodana informacja, że na pustej bazie przy pierwszym uruchomieniu wczytują się dane przykładowe.
- dodane polecenie `./gradlew test` oraz uruchomienie na PostgreSQL z uwagą o polu *Active profiles* w IntelliJ.
- dane logowania do konsoli H2 (JDBC URL, użytkownik, puste hasło) zapisane w czytelnej liście.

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

## Gałąź `m1-csv`

### Etap 2D: CSV i dane przykładowe

#### `feat(csv): add CsvMapper interface, generic CsvService and tests`

- `CsvMapper<T>`: generyczny interfejs strategii mapowania między obiektem a wierszem CSV (`nazwaZbioru`, `naglowki`, `doWiersza`, `zWiersza`).
- `CsvWiersz<T>` i `CsvImportException`: para `(numerWiersza, obiekt)` oraz wyjątek formatujący komunikat `plik <nazwa>, wiersz <N>: <przyczyna>`.
- `CsvService`: generyczny eksport i import na Apache Commons CSV (separator `;`, UTF-8 z BOM przy eksporcie pod Excela, tolerowanie BOM przy imporcie, weryfikacja nagłówków i liczby kolumn).
- testy: `CsvServiceTest` (4 przypadki: znaki specjalne `;`, `,`, `"`, polskie znaki, BOM, puste pola jako `null`, odczyt/zapis pliku oraz raportowanie numeru wiersza przy błędzie).

#### `feat(csv): add CSV mappers for firms, price list, fairs and contracts`

- `CsvZbior<T>`: rozszerzenie `CsvMapper<T>` o `kolejnoscImportu`, `pobierzDoEksportu` i `zapiszLubAktualizuj` (dodanie kolejnego zbioru w m2 wymaga tylko nowej klasy mappera).
- `CsvPola`: wspólne parsowanie pól wymaganych i opcjonalnych, dat ISO `yyyy-MM-dd`, kwot z kropką dziesiętną, enumów oraz walidacja Bean Validation (`Validator`).
- mappery po kluczach biznesowych: `BiuroCsvMapper`, `KlientCsvMapper`, `DostawcaCsvMapper` (przez serwisy firm), `CennikCsvMapper`, `TargiCsvMapper` (kontrola `dataOd <= dataDo`), `UmowaCsvMapper` (zachowanie numeru umowy i kontrola biura targów).
- testy: `CsvMapperyPodstawoweTest` (6 przypadków round-trip `obiekt → wiersz → obiekt`).

#### `feat(csv): add orders and receivables mappers with transactional import service`

- `ZamowienieStoiskaCsvMapper`: upsert zamówień stoisk po numerze z zachowaniem numeracji z pliku i delegacją do `ZamowienieStoiskaService` (tworzy lub przelicza należności jak API).
- `NaleznoscCsvMapper`: aktualizacja istniejących należności po numerze zamówienia (termin, status, data opłaty; nieznane zamówienie → błąd).
- `CsvImportWynik` i `CsvSynchronizacjaService`: transakcyjny eksport i import pojedynczego zbioru oraz wszystkich 8 zbiorów naraz w wymaganej kolejności; błąd w dowolnym wierszu wycofuje całość.
- testy: `CsvMapperyZamowienTest` (round-trip) oraz `CsvImportTest` z plikami w `src/test/resources/csv/*.csv` (pełny import, eksport + ponowny import upsert z identycznym raportem, wycofanie całej transakcji z podaniem wiersza błędu).

#### `feat(csv): add CSV REST endpoints and startup seed data loader`

- `CsvEksportWszystkoResponse` i `CsvController`: `GET /api/csv/{zbior}` (`Content-Disposition: attachment`), `POST /api/csv/{zbior}` (multipart), `POST /api/csv/eksport-wszystko` i `POST /api/csv/import-wszystko` (`./export/`).
- `src/main/resources/seed/*.csv`: komplet danych przykładowych (1 biuro, 5 klientów z różnych branż, 2 dostawców `ZABUDOWA`, 6 pozycji cennika, 2 edycje targów pracy, 4 umowy, 6 zamówień stoisk, 6 należności z oboma statusami).
- `SeedDataRunner`: `ApplicationRunner` ładujący dane przykładowe wyłącznie przy pustej bazie (`targi.seed.enabled`, wyłączone w testach).
- testy: `CsvControllerTest` (`@WebMvcTest`, 4 przypadki) oraz `SeedDataRunnerTest` (`@SpringBootTest`).

#### `docs: document CSV module, seed data and m1-csv branch`

- `docs/DOKUMENTACJA.md`: sekcja Osoby D z opisem klas modułu CSV i uzasadnieniem wzorca Strategy oraz wpisy w tabeli „Realizacja funkcji m1”.
- `docs/BRANCHES.md`: wiersz gałęzi `m1-csv`.
- `docs/COMMITS.md`: szczegółowe opisy commitów etapu 2D.

## Gałąź `m1-cennik-umowy`

### Etap 2B: cennik, targi i umowy

#### `feat(m1): implement price list, fairs and contracts modules with tests and docs`

- `PozycjaCennikaRequest`, `PozycjaCennikaResponse`, `PozycjaCennikaService`, `PozycjaCennikaController` (`/api/cennik`): CRUD pozycji cennika, normalizacja ceny do skali 2 (`HALF_UP`), kontrola unikalności pary `(typStoiska, strefa)` (`409`), blokada usunięcia pozycji użytej w zamówieniu stoiska (`409`) oraz `404` przy braku encji.
- `TargiRequest`, `TargiResponse`, `TargiService`, `TargiController` (`/api/targi`): CRUD targów z walidacją `dataOd <= dataDo` (`@AssertTrue` → `400`), kontrolą unikalności nazwy (`409`) i istnienia biura (`404`).
- `UmowaRepository`, `NumerUmowyGenerator`: metoda `findByNumerStartingWith` oraz generowanie numerów umów `UM/{rok}/{NNNN}` z zerami wiodącymi na podstawie najwyższego istniejącego numeru w roku.
- `UmowaRequest`, `UmowaResponse`, `UmowaService`, `UmowaController` (`/api/umowy`): CRUD umów; sprawdzanie istnienia klienta, biura i targów (`404`), zgodności biura targów z biurem umowy (`409`), zachowanie numeru umowy przy `PUT` i blokada usunięcia umowy mającej zamówienia (`409`).
- testy: `PozycjaCennikaServiceTest` (7 przypadków), `PozycjaCennikaControllerTest` (4), `TargiServiceTest` (5), `TargiControllerTest` (2), `NumerUmowyGeneratorTest` (4), `UmowaServiceTest` (6) i `UmowaControllerTest` (3).
- `docs/BRANCHES.md`, `docs/DOKUMENTACJA.md`, `docs/COMMITS.md`: wpis gałęzi `m1-cennik-umowy`, sekcja Osoby B z opisem klas i realizacją funkcji m1 oraz opis commita etapu 2B.

## Gałąź `m1-domkniecie`

### Etap 3: domknięcie

#### `docs: add domain model class diagram in PlantUML`

- `docs/diagramy/model.puml`: diagram klas modelu domeny w PlantUML, pogrupowany według pakietów
  (`firma`, `cennik`, `targi`, `umowa`, `zamowienie`, `naleznosc`).
- `docs/diagramy/model.png`: obraz diagramu wygenerowany z pliku `model.puml`.
- pokazuje dziedziczenie `Firma` → `FirmaKlient`, `BiuroTargow`, `DostawcaUslug` oraz
  `Zamowienie` → `ZamowienieStoiska` (metoda abstrakcyjna `obliczKwote()`).
- pokazuje obiekt wartości `Adres` osadzony w `Firma`, enumy i relacje z krotnościami
  (m.in. `Umowa` 1 – 0..* `Zamowienie`, `Naleznosc` 0..1 → 1 `Zamowienie`, `wykonawca` 0..1 w `ZamowienieStoiska`).
- diagram wymagany w specyfikacji etapu 3 (`docs/diagramy/model.puml`) i w dokumentacji (schematy dziedziczenia klas).

#### `docs: add m1-domkniecie branch and close commit log for m1`

- `docs/BRANCHES.md`: wiersz gałęzi `m1-domkniecie`.
- `docs/COMMITS.md`: opis brakującego commita `docs: update README with report endpoints and seed info`
  (sekcja „Integracja gałęzi roboczych”) oraz opisy commitów etapu 3.

#### `docs: add class diagram and legend to documentation`

- `docs/DOKUMENTACJA.md`: sekcja „Diagram klas” z obrazem `model.png`, linkiem do źródła `model.puml` i legendą
  (klasy `C`, abstrakcyjne `A`, enumy `E`, linie ciągłe i przerywane, dziedziczenie, kompozycja, krotności `1`, `0..1`, `*`).
- `docs/COMMITS.md`: opis commita.

#### `feat(m1): add home page with links to report, Swagger, H2 and CSV`

- `StronaGlownaController` (pakiet `common`): `GET /` zwraca widok `index`.
- `templates/index.html`: strona główna w stylu raportu z linkami do raportu umów (HTML i JSON), Swagger UI,
  konsoli H2 (z danymi logowania), pobierania ośmiu zbiorów CSV i list zasobów REST.
- `StronaGlownaControllerTest` (2 przypadki, `@WebMvcTest`): status `200`, tytuł strony oraz obecność linków
  do raportu, Swaggera, H2 i wszystkich ośmiu zbiorów CSV.
- `README.md`: adres strony głównej w tabeli najważniejszych adresów.
- `docs/DOKUMENTACJA.md`: opis `StronaGlownaController` oraz wiersz w tabeli „Realizacja funkcji m1”.
- `docs/COMMITS.md`: opis commita.

## Gałąź `m1-frontend`

### Panel użytkownika

#### `feat(front): add user panel for browsing and editing data via REST API`

- `src/main/resources/static/app.html`, `app.css`, `app.js`: statyczny panel pod `/app.html` do wprowadzania,
  odczytu, aktualizacji i usuwania danych wszystkich ośmiu zasobów przez istniejące REST API.
- listy rozwijane powiązań (klient, biuro, targi, umowa, pozycja cennika, wykonawca), filtry po powiązaniach,
  przyciski przejść do powiązanych danych (np. zamówienia dostawcy) oraz sumy m² i kwot w stopce tabel.
- komunikaty błędów z backendu (`400` z listą pól, `404`, `409`) pokazywane nad tabelą.
- należności tylko do odczytu z akcjami „Opłać” i „Zmień termin”.
- panel jest odpowiedzią na uwagę prowadzącej o możliwości pracy użytkownika z systemem (wprowadzanie, odczyt,
  aktualizacja i usuwanie danych z zachowaniem powiązań); bez zmian w kodzie backendu.

#### `feat(front): link user panel from home page and cover it with tests`

- `templates/index.html`: sekcja „Panel użytkownika” z linkiem do `/app.html`.
- `StronaGlownaControllerTest`: dwa nowe przypadki, link do panelu na stronie głównej oraz odpowiedź `200`
  dla `/app.html` ze skryptem `app.js` i stylami `app.css`.

#### `docs: document user panel and m1-frontend branch`

- `README.md`: adres panelu w tabeli najważniejszych adresów.
- `docs/DOKUMENTACJA.md`: technologia frontendu, opis plików i budowy panelu oraz wiersz w tabeli „Realizacja funkcji m1”.
- `docs/BRANCHES.md`: wiersz gałęzi `m1-frontend`.
- `docs/COMMITS.md`: opisy commitów gałęzi `m1-frontend`.

## Gałąź `m2`

### Etap 0: rozszerzenie modelu domeny i szkielet uprawnień

#### `feat(common): add ForbiddenException and extend RodzajUslugi enum`

- `GlobalExceptionHandler`: obsługa `ForbiddenException` mapowana na kod HTTP `403 Forbidden` w formacie `ErrorResponse`.
- `RodzajUslugi`: rozszerzenie słownika specjalizacji dostawców o siedem nowych typów wymaganych w m2 (`MEDIA`, `WYDAWCA_KATALOGU`, `RESTAURACJA`, `HOTEL`, `PARKING`, `KOMISJA_KONKURSOWA`, `PLASTYK`) przy zachowaniu zgodności z `ZABUDOWA` (`EnumType.STRING`).
- `docs/BRANCHES.md`: wpis dla gałęzi kamienia milowego `m2`.
- testy: przypadek `403` w `GlobalExceptionHandlerTest` oraz testy walidacji wykonawcy innych rodzajów usług w `DostawcaUslugServiceTest` i `ZamowienieServiceTest`.

#### `fix(common): add missing ForbiddenException class`

- `ForbiddenException`: dodanie do repozytorium klasy wyjątku `ForbiddenException` pominiętej przy indeksowaniu nowego pliku w poprzednim commicie.

#### `feat(usluga): add JednostkaMiary and PozycjaCennikaUslug entity with repository`

- `JednostkaMiary`: enum jednostek rozliczeniowych usług dodatkowych (`SZT`, `STRONA`, `OSOBA`, `NOCLEG`, `PRODUKT`, `M`, `M2`) z metodą `czyWymagaCalkowitej()` odróżniającą pozycje sztukowe od metrażowych.
- `PozycjaCennikaUslug`: encja pozycji cennika usług dodatkowych (`pozycja_cennika_uslug`) z unikalnym kodem, rodzajem usługi, jednostką, ceną jednostkową (skala 2), flagą `wymagaZabudowyOrganizatora` oraz wymogiem podania szczegółów zamówienia.
- `PozycjaCennikaUslugRepository`: zapytania `findByKod`, `findByRodzajUslugi` oraz `findByWymagaZabudowyOrganizatora`.
- testy: `JednostkaMiaryTest` oraz `PozycjaCennikaUslugRepositoryTest` (`@DataJpaTest`).

#### `feat(zamowienie): add ZamowienieUslugi entity and extend repositories`

- `ZamowienieUslugi`: nowa podklasa abstrakcyjnego `Zamowienie` (`@Inheritance(JOINED)`, tabela `zamowienie_uslugi`) z ilością, opcjonalnymi szczegółami, pozycją cennika usług i wymaganym wykonawcą; polimorficzne `obliczKwote()` = ilość × cena jednostkowa (skala 2, `HALF_UP`).
- `ZamowienieUslugiRepository`: metody `existsByPozycjaCennikaUslugId`, `existsByWykonawcaId`, `findByWykonawcaId`, `findByUmowaId`.
- `ZamowienieStoiskaRepository`, `ZamowienieRepository`, `DostawcaUslugRepository`: metody pomocnicze pod reguły m2 (weryfikacja posiadania stoiska i zabudowy organizatora w umowie, filtrowanie zamówień po wykonawcy i umowie, filtrowanie dostawców po rodzaju usługi).
- testy: `ZamowienieUslugiTest` (czysty JUnit 5) oraz `ZamowienieUslugiRepositoryTest` (`@DataJpaTest` na pełnej hierarchii `Zamowienie`).

#### `feat(auth): add user context and role permissions skeleton with tests`

- `RolaUzytkownika`, `KontekstUzytkownika`: model trzech ról (`BIURO`, `KSIEGOWOSC`, `DOSTAWCA`) oraz domyślny kontekst `BIURO` zapewniający kompatybilność wsteczną istniejących testów m1.
- `AktualnyUzytkownik`: komponent przechowujący aktywny kontekst użytkownika w `ThreadLocal`.
- `UprawnieniaService`: wspólny serwis kontroli dostępu (`wymagajBiura`, `wymagajBiuraLubKsiegowosci`, `czyWidziZamowienie`, `wymagajOdczytuZamowienia` → `ForbiddenException`).
- testy: `UprawnieniaServiceTest` (4 przypadki dla wszystkich ról, izolacji zamówień dostawcy i czyszczenia `ThreadLocal`).

#### `docs: document M2 stage 0 domain extensions and commit log`

- `docs/DOKUMENTACJA.md`: uzupełnienie architektury (`ForbiddenException` → `403`, pakiety `usluga` i `auth`), opis nowych klas modelu domeny i szkieletu uprawnień oraz dopisanie tabel `pozycja_cennika_uslug` i `zamowienie_uslugi` w schemacie bazy.
- `docs/COMMITS.md`: szczegółowe opisy wszystkich commitów Etapu 0 na gałęzi `m2`.

## Gałąź `m2-uprawnienia-auth`

### Etap 2A: role, przełączanie użytkownika i uprawnienia

#### `feat(auth): add header authorization interceptor and WebMvc config`

- `docs/BRANCHES.md`: dopisany wiersz dla gałęzi `m2-uprawnienia-auth`.
- `GlobalExceptionHandler`: obsługa `IllegalArgumentException` mapowana na kod HTTP `400 Bad Request` w formacie `ErrorResponse`.
- `AutoryzacjaInterceptor`: `HandlerInterceptor` odczytujący nagłówki `X-Rola` i `X-Dostawca-Id` (brak `X-Rola` = domyślnie `BIURO`; nieznana rola, brak lub błędny format `X-Dostawca-Id` → `400`; nieistniejący dostawca → `404`), czyszczący `ThreadLocal` w `preHandle` oraz `afterCompletion`.
- `WebMvcConfig`: rejestracja interceptora dla `/api/**` z wyłączeniem `/api/auth/uzytkownicy`; wstrzykiwanie `ObjectProvider` chroni istniejące testy `@WebMvcTest` przed wymuszeniem zależności auth.
- testy: `AutoryzacjaInterceptorTest` (`@WebMvcTest`, 8 przypadków: domyślne `BIURO`, `KSIEGOWOSC` z czyszczeniem kontekstu, poprawny `DOSTAWCA`, błędy `400`/`404`, wyłączenie `/api/auth/uzytkownicy`).

#### `feat(auth): add AuthController for user switching and OpenAPI headers`

- `ProfilUzytkownikaDto`: rekord profilu użytkownika (`rola`, `dostawcaId`, `etykieta`, `rodzajUslugi`) z metodami fabrycznymi `biuro()`, `ksiegowosc()`, `dostawca(DostawcaUslug)`.
- `AuthService`: zwraca listę dostępnych profili (Biuro targów, Księgowość oraz dostawcy z bazy posortowani po nazwie) i aktywny profil z `AktualnyUzytkownik`.
- `AuthController`: endpointy `GET /api/auth/uzytkownicy` oraz `GET /api/auth/ja`.
- `OpenApiConfig`: konfiguracja OpenAPI `2.0` oraz `OperationCustomizer` dodający w Swagger UI opcjonalne nagłówki `X-Rola` (z listą 3 ról) i `X-Dostawca-Id` (pomija `/api/auth/uzytkownicy`, bez duplikacji).
- testy: `AuthControllerTest` (`@WebMvcTest`, 5 przypadków) oraz `OpenApiConfigTest` (czysty JUnit 5, 2 przypadki).

#### `feat(auth): enforce write permissions across firm, price list, fair and contract services`

- `AbstractFirmaService`, `FirmaKlientService`, `BiuroTargowService`, `DostawcaUslugService`: dodany `UprawnieniaService` jako ostatni parametr konstruktora i wywołanie `wymagajBiura()` w `create`, `update`, `delete` (odczyt pozostaje otwarty dla wszystkich ról).
- `PozycjaCennikaService`, `TargiService`, `UmowaService`: dodany `UprawnieniaService` i wywołanie `wymagajBiura()` w `create`, `update`, `delete`.
- testy: zaktualizowane konstruktory oraz dodane przypadki `403` (dla `KSIEGOWOSC` i `DOSTAWCA`) i odczytu w `FirmaKlientServiceTest`, `BiuroTargowServiceTest`, `DostawcaUslugServiceTest`, `PozycjaCennikaServiceTest`, `TargiServiceTest`, `UmowaServiceTest`.

#### `feat(auth): enforce role-based access and filtering on orders, receivables, report and CSV`

- `ZamowienieStoiskaService`: `findAll()` filtruje po `wykonawcaId` dla roli `DOSTAWCA`, `findById()` wywołuje `wymagajOdczytuZamowienia(...)` (`403` dla cudzych i nieprzypisanych zamówień), a operacje zapisu (`create`, `createWithNumer`, `update`, `delete`) wymagają roli `BIURO`.
- `NaleznoscService`, `RaportService`: wywołanie `wymagajBiuraLubKsiegowosci()` we wszystkich metodach publicznych (`DOSTAWCA` → `403`).
- `CsvController`: wywołanie `wymagajBiura()` we wszystkich czterech endpointach `/api/csv/**` (`KSIEGOWOSC` i `DOSTAWCA` → `403`).
- testy: rozszerzone `ZamowienieServiceTest`, `NaleznoscServiceTest`, `RaportServiceTest` oraz `CsvControllerTest` (weryfikacja filtrowania i odpowiedzi `403`).

#### `docs: document authorization module, permission matrix and m2-uprawnienia-auth branch`

- `docs/DOKUMENTACJA.md`: obsługa `IllegalArgumentException` (`400`), opis klas Etapu 2A, uzasadnienie decyzji projektowych, macierz uprawnień m2 oraz sekcja „Realizacja funkcji m2”.
- `docs/COMMITS.md`: szczegółowe opisy wszystkich 5 commitów na gałęzi `m2-uprawnienia-auth`.


## Gałąź `m2-uslugi-cennik`

### Etap 2B: dostawcy usług dodatkowych i cennik usług

#### `feat(firma): add supplier service-type filter and block deletion when used in service orders`

- `docs/BRANCHES.md`: dopisany wiersz dla gałęzi `m2-uslugi-cennik` (utworzonej z `m2` po scaleniu etapu 2A).
- `DostawcaUslugService`: przeciążona metoda `findAll(RodzajUslugi)` filtrująca dostawców przez `DostawcaUslugRepository.findByRodzajUslugi` i sortująca wynik po `id`; `null` oznacza brak filtra i wywołanie odziedziczonego `findAll()`, dzięki czemu zachowanie z m1 pozostaje bez zmian.
- `DostawcaUslugService`: konstruktor przyjmuje dodatkowo `ZamowienieUslugiRepository`, a `sprawdzCzyMoznaUsunac` sprawdza teraz oba powiązania — zamówienie stoiska oraz zamówienie usługi dodatkowej (`existsByWykonawcaId`) — każde z osobnym komunikatem `409`.
- `DostawcaUslugController`: `GET /api/dostawcy` przyjmuje opcjonalny parametr `?rodzajUslugi=` (`@RequestParam(required = false)`); błędna wartość enuma kończy się kodem `400` z domyślnej obsługi Springa.
- testy: `DostawcaUslugServiceTest` rozszerzony do 7 przypadków — filtrowanie z filtrem i bez, odczyt słownika przez rolę `DOSTAWCA`, blokada usunięcia dostawcy powiązanego z zamówieniem usługi dodatkowej oraz zachowane przypadki z m1 i 2A.

#### `feat(usluga): add service price list DTOs and PozycjaCennikaUslugService with tests`

- `PozycjaCennikaUslugRequest`: rekord wejściowy z walidacją Bean Validation (`kod` `@NotBlank` max 40, `nazwa` `@NotBlank`, `rodzajUslugi` i `jednostka` `@NotNull`, `cenaJednostkowa` `@DecimalMin` większa od 0, `opisWymaganychSzczegolow` max 255).
- `PozycjaCennikaUslugResponse`: rekord wyjściowy z metodą fabryczną `from(PozycjaCennikaUslug)`, dzięki czemu encja nie opuszcza warstwy serwisu.
- `PozycjaCennikaUslugService`: `findAll(RodzajUslugi, Boolean)` z opcjonalnymi filtrami (pierwszy filtr trafia do zapytania pochodnego repozytorium, drugi dokładany strumieniem, wynik sortowany po `id`), `findById` z `404`, `create` i `update` z kontrolą unikalności `kod` (`409`) oraz normalizacją ceny do skali 2 `HALF_UP`, `delete` z blokadą pozycji użytej w zamówieniu usługi (`ZamowienieUslugiRepository.existsByPozycjaCennikaUslugId` → `409`); wszystkie operacje zapisu wywołują `UprawnieniaService.wymagajBiura()`.
- testy: `PozycjaCennikaUslugServiceTest` (Mockito, 12 przypadków) — duplikat kodu, zaokrąglanie ceny przy tworzeniu i aktualizacji, `403` dla ról `KSIEGOWOSC` i `DOSTAWCA`, `404` dla nieistniejącego id, oba warianty filtrowania oraz blokada usunięcia użytej pozycji.

#### `feat(usluga): add PozycjaCennikaUslugController with filtering and WebMvc tests`

- `PozycjaCennikaUslugController`: REST CRUD pod `/api/cennik-uslug` — `GET` z opcjonalnymi filtrami `?rodzajUslugi=` i `?wymagaZabudowy=`, `GET /{id}`, `POST` (`201`), `PUT /{id}`, `DELETE /{id}` (`204`); walidacja żądań przez `@Valid`, brak encji w sygnaturach.
- testy: `PozycjaCennikaUslugControllerTest` (`@WebMvcTest`, 10 przypadków) — lista z filtrami i bez, przekazanie parametrów do serwisu, `201` dla poprawnego żądania, `400` dla pustego kodu, niedodatniej ceny i nieznanej wartości `jednostka`, `409` dla duplikatu kodu, `404` dla nieistniejącego id, `204` przy usunięciu oraz `403` przy braku uprawnień.

#### `docs: document additional services price list and m2-uslugi-cennik branch`

- `docs/DOKUMENTACJA.md`: nowa sekcja „Osoba B: dostawcy usług dodatkowych i cennik usług (m2, etap 2B)" z opisem klas, powiązań i mechanizmów obiektowych oraz uzasadnieniem decyzji projektowych (przeciążenie zamiast zmiany `AbstractFirmaService`, kolejność filtrów, wspólna reguła zaokrąglania cen z cennikiem stoisk).
- `docs/DOKUMENTACJA.md`: sześć nowych wierszy w tabeli „Realizacja funkcji m2" (filtr dostawców, obie blokady usuwania, CRUD cennika usług, unikalny kod i skala ceny, ograniczenie zapisu do roli `BIURO`).
- `docs/COMMITS.md`: szczegółowe opisy wszystkich 4 commitów na gałęzi `m2-uslugi-cennik`.


## Gałąź `m2-zamowienia-uslug`

### Etap 2C: zamówienia usług dodatkowych i zbiorczy widok zamówień

#### `feat(zamowienie): add service order DTOs and ZamowienieUslugiService with domain rules`

- `docs/BRANCHES.md`: dopisany wiersz dla gałęzi `m2-zamowienia-uslug` (utworzonej z `m2` po scaleniu etapu 2B).
- `ZamowienieUslugiRequest`: rekord wejściowy z walidacją Bean Validation (`dataZlozenia`, `umowaId`, `pozycjaCennikaUslugId`, `wykonawcaId` `@NotNull`, `ilosc` większa od 0, `szczegoly` max 1000).
- `ZamowienieUslugiResponse`: rekord wyjściowy z danymi umowy, pozycji cennika i wykonawcy oraz kwotą z `obliczKwote()`; metoda fabryczna `from(ZamowienieUslugi)`.
- `ZamowienieUslugiService`: `findAll(umowaId)`, `findById`, `create`, `createWithNumer`, `update` i `delete`. Reguły domenowe: umowa musi mieć zamówienie stoiska, usługi wymagające zabudowy organizatora wymagają stoiska zabudowanego przez organizatora, rodzaj wykonawcy musi zgadzać się z rodzajem pozycji, jednostki całkowite nie przyjmują ilości ułamkowych, ilość jest normalizowana do skali 2 (`HALF_UP`) i musi być dodatnia, a pozycje z `wymagaSzczegolow` wymagają niepustych szczegółów.
- `ZamowienieUslugiService`: cykl życia należności jak przy stoiskach (utworzenie `NIEOPLACONA` z terminem 14 dni, przeliczenie kwoty przy aktualizacji, usunięcie razem z zamówieniem, blokada dla `OPLACONA`); zapis wymaga roli `BIURO`, dostawca widzi tylko własne zamówienia, a cudze kończą się `403`.
- testy: `ZamowienieUslugiServiceTest` (Mockito, 23 przypadki) — każda reguła domenowa, `404` dla brakujących obiektów, `403` dla roli `KSIEGOWOSC` i cudzego zamówienia dostawcy, ułamkowa ilość dla jednostki `M`, duplikat numeru w `createWithNumer`, przeliczanie i usuwanie nieopłaconej należności oraz blokada opłaconej.

#### `feat(zamowienie): add REST controller for additional service orders with tests`

- `ZamowienieUslugiController`: REST CRUD pod `/api/zamowienia-uslug` — `GET` z opcjonalnym `?umowaId=`, `GET /{id}`, `POST` (`201`), `PUT /{id}`, `DELETE /{id}` (`204`); walidacja żądań przez `@Valid`, w sygnaturach wyłącznie rekordy DTO.
- testy: `ZamowienieUslugiControllerTest` (`@WebMvcTest`, 9 przypadków) — lista bez filtra i z `umowaId`, `404` dla nieistniejącego zamówienia, `403` dla cudzego zamówienia, `400` dla niedodatniej ilości i braku `wykonawcaId`, `201` dla poprawnego żądania, `409` dla naruszenia reguły biznesowej oraz `204` przy usunięciu.

#### `feat(zamowienie): add polymorphic combined orders endpoint with role filtering`

- `ZamowienieZbiorczeResponse`: wspólny rekord dla zamówień obu typów (`typ` `STOISKO` albo `USLUGA`, opis, nazwa klienta, wykonawca, rodzaj usługi, kwota, status należności).
- `ZamowienieZbiorczeService`: pobiera zamówienia z `ZamowienieRepository` (wszystkie albo wybranej umowy), rozpoznaje typ przez `instanceof` i liczy kwotę polimorficznym `obliczKwote()`; wynik filtruje przez `UprawnieniaService.czyWidziZamowienie`, a statusy należności pobiera jednym zapytaniem; dla roli `DOSTAWCA` należności nie są odczytywane (`statusNaleznosci` = `null`).
- `ZamowienieZbiorczeController`: `GET /api/zamowienia` z opcjonalnym `?umowaId=`.
- testy: `ZamowienieZbiorczeServiceTest` (Mockito, 5 przypadków — oba typy ze statusami, stoisko bez wykonawcy, widok `KSIEGOWOSC`, filtrowanie dla `DOSTAWCA` bez należności, filtr po umowie) oraz `ZamowienieZbiorczeControllerTest` (`@WebMvcTest`, 2 przypadki).

#### `docs: document additional service orders and m2-zamowienia-uslug branch`

- `docs/DOKUMENTACJA.md`: nowa sekcja „Osoba C: zamówienia usług dodatkowych i zbiorczy widok zamówień (m2, etap 2C)" z opisem klas, reguł domenowych i uzasadnieniem decyzji projektowych (cykl życia należności, kolejność walidacji i generowania numeru, rozpoznawanie typu przez `instanceof`, brak odczytu należności dla `DOSTAWCA`).
- `docs/DOKUMENTACJA.md`: sześć nowych wierszy w tabeli „Realizacja funkcji m2" (CRUD zamówień usług, warunki zamówienia, ilość i szczegóły, cykl należności, uprawnienia, widok zbiorczy).
- `docs/COMMITS.md`: szczegółowe opisy wszystkich 4 commitów na gałęzi `m2-zamowienia-uslug`.
