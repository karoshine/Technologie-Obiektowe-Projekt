# Targi pracy

Aplikacja backendowa (Spring Boot) do obsługi targów pracy — projekt z przedmiotu **Technologie obiektowe**.
Obsługuje firmy (klientów, biura targów, dostawców zabudowy), cennik powierzchni, targi, umowy, zamówienia stoisk, rozliczanie należności, raport umów oraz eksport/import danych do CSV.

Przy pierwszym uruchomieniu na pustej bazie automatycznie wczytują się dane przykładowe.

## Wymagania

- **JDK 25** (nic więcej — Gradle działa przez wrappera `./gradlew`, a domyślna baza H2 zapisuje się lokalnie w `./data/targi`)
- opcjonalnie **PostgreSQL** (`localhost:5432`)

## Uruchomienie

**W IntelliJ IDEA:** otwórz katalog projektu, poczekaj na import Gradle i uruchom klasę `TargiApplication`.

**Z terminala (domyślnie na H2):**
```bash
./gradlew bootRun
```

**Testy:**
```bash
./gradlew test
```

### Uruchomienie na PostgreSQL (opcjonalnie)

1. Utwórz użytkownika i bazę w PostgreSQL:
```sql
CREATE USER targi WITH PASSWORD 'targi';
CREATE DATABASE targi OWNER targi;
```
2. Uruchom aplikację z profilem `postgres`:
```bash
./gradlew bootRun --args='--spring.profiles.active=postgres'
```
*(W IntelliJ wpisz `postgres` w polu **Active profiles** konfiguracji uruchomienia).*

## Najważniejsze adresy

| Opis | Adres |
| --- | --- |
| Strona główna (linki do wszystkiego poniżej) | http://localhost:8080/ |
| Panel użytkownika (dodawanie, przeglądanie, edycja i usuwanie danych) | http://localhost:8080/app.html |
| Raport umów (HTML) | http://localhost:8080/raport/umowy |
| Raport umów (JSON) | http://localhost:8080/api/raporty/umowy |
| Swagger UI (REST API i CSV) | http://localhost:8080/swagger-ui.html |
| Konsola H2 (tylko profil domyślny) | http://localhost:8080/h2-console |

**Logowanie do konsoli H2:**
- **JDBC URL:** `jdbc:h2:file:./data/targi`
- **User Name:** `sa`
- **Password:** *(puste)*

## Dokumentacja

- [docs/DOKUMENTACJA.md](docs/DOKUMENTACJA.md) — technologie, architektura, opisy klas i schemat bazy
- [docs/BRANCHES.md](docs/BRANCHES.md) — opis gałęzi
- [docs/COMMITS.md](docs/COMMITS.md) — szczegółowe opisy commitów
