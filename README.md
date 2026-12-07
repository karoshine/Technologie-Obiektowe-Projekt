# Targi pracy

Aplikacja do obsługi targów branżowych w wariancie targów pracy. Biuro targów organizuje targi,
podpisuje z firmami umowy na stoiska, przyjmuje zamówienia stoisk i rozlicza należności.
Projekt zaliczeniowy z przedmiotu Technologie obiektowe.

## Wymagania

- JDK 25
- nic więcej do uruchomienia domyślnego: Gradle pobiera się przez wrapper, baza H2 działa w pliku `./data/targi`
- opcjonalnie PostgreSQL, jeśli aplikacja ma działać na nim zamiast H2

## Uruchomienie

IntelliJ IDEA: otwórz katalog projektu, poczekaj na import Gradle i uruchom klasę `TargiApplication`.

Z wiersza poleceń:

```
./gradlew bootRun
```

### Na PostgreSQL (opcjonalnie)

1. Utwórz użytkownika i bazę (np. w `psql` jako `postgres`):

```
CREATE USER targi WITH PASSWORD 'targi';
CREATE DATABASE targi OWNER targi;
```

2. Uruchom z profilem `postgres`:

```
./gradlew bootRun --args='--spring.profiles.active=postgres'
```

W IntelliJ: w konfiguracji uruchomienia `TargiApplication` wpisz `postgres` w polu *Active profiles*.
Dane połączenia (`localhost:5432`, baza `targi`, użytkownik `targi`, hasło `targi`) są w
`src/main/resources/application-postgres.properties`. Tabele tworzy Hibernate przy starcie.

Testy:

```
./gradlew test
```

## Adresy

| Co | Adres |
| --- | --- |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Konsola H2 (tylko przy domyślnym uruchomieniu) | http://localhost:8080/h2-console |

Logowanie do konsoli H2: JDBC URL `jdbc:h2:file:./data/targi`, użytkownik `sa`, hasło puste.

## Dokumentacja

- [docs/DOKUMENTACJA.md](docs/DOKUMENTACJA.md): technologie, architektura, opis klas, schemat bazy
- [docs/BRANCHES.md](docs/BRANCHES.md): opisy gałęzi
- [docs/COMMITS.md](docs/COMMITS.md): szczegółowe opisy commitów
