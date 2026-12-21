# Gałęzie

| Gałąź | Utworzona z | Cel | Właściciel |
| --- | --- | --- | --- |
| `main` | — | Wersje oddawane po każdym kamieniu milowym | zespół |
| `m1` | `main` | Kamień milowy m1: konfiguracja, model domeny, integracja gałęzi roboczych m1 | Osoba A (etapy 0–1), integrator (etap 3) |
| `m1-firmy` | `m1` | Etap 2A: CRUD firm-klientów, biur targów i dostawców usług z regułami NIP i usuwania | Osoba A |
| `m1-cennik-umowy` | `m1` | Etap 2B: CRUD cennika powierzchni, targów oraz umów z generatorem numerów | Osoba B |
| `m1-zamowienia-naleznosci` | `m1` | Etap 2C: CRUD zamówień stoisk, obsługa należności oraz raport umów (JSON i Thymeleaf) | Osoba C |
| `m1-csv` | `m1` | Etap 2D: generyczny eksport i import CSV wszystkich zbiorów oraz ładowanie danych przykładowych przy starcie | Osoba D |
| `m1-domkniecie` | `m1` | Etap 3: domknięcie m1 (diagram modelu, uzupełnienie dokumentacji i opisów commitów, weryfikacja) | Szymon (integrator) |
| `m1-frontend` | `m1` | Panel użytkownika: statyczny frontend do wprowadzania, odczytu, edycji i usuwania danych przez REST API | Szymon |
| `m2` | `main` | Kamień milowy m2: rozszerzenie modelu o usługi dodatkowe, księgowość i uprawnienia oraz integracja gałęzi roboczych m2 | zespół / integrator |
| `m2-uprawnienia-auth` | `m2` | Etap 2A: role użytkowników, interceptor nagłówków, przełączanie profilu i kontrola dostępu w API | Osoba A |
| `m2-uslugi-cennik` | `m2` | Etap 2B: filtr dostawców po rodzaju usługi oraz CRUD cennika usług dodatkowych | Osoba B |
| `m2-zamowienia-uslug` | `m2` | Etap 2C: CRUD zamówień usług dodatkowych z regułami domenowymi i cyklem należności oraz zbiorczy widok wszystkich zamówień | Osoba C |
