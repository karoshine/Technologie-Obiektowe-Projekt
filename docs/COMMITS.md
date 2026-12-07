# Opisy commitów

W gicie commity mają jednolinijkowe tytuły po angielsku (Conventional Commits).
Szczegółowy opis każdego commita jest tutaj: co zmienia, w których plikach i dlaczego.
Wpisy są pogrupowane według gałęzi i etapu, w kolejności commitów. Commit rozpoznaje się po tytule
(`git log --oneline`).

## Gałąź `m1`

### Etap 0: konfiguracja projektu (Osoba A)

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
- `docs/COMMITS.md`: ten plik, z opisami commitów etapu 0.
