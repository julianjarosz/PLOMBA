# 5. Migracje bazy danych: Flyway

Date: 2026-12-17

## Status

Accepted

## Context

Schemat bazy PostgreSQL (z rozszerzeniem PostGIS) będzie się zmieniał wraz z rozwojem aplikacji. Każda zmiana musi trafić do wszystkich środowisk: lokalnych, testowych i produkcyjnego.

Z poprzednich projektów wiemy, że ręczne wgrywanie zmian na serwer jest zawodne: łatwo o pominięcie zmiany, a aplikacja nie startuje albo zwraca błędy, bo schemat nie pasuje do kodu.

API będzie działać w dwóch kopiach (zob. ADR 6), więc migracja nie może wykonać się dwa razy.

Rozważane opcje:
1. Hibernate `ddl-auto=update` – automatyczne zmiany schematu na podstawie encji; bez kontroli i historii, ryzykowne na produkcji.
2. Ręczne skrypty SQL wgrywane na serwer.
3. Liquibase – migracje w XML/YAML/SQL, niezależność od bazy, automatyczne cofanie zmian.
4. Flyway – migracje jako wersjonowane pliki SQL.

## Decision

Używamy **Flyway**:
- migracje to pliki SQL w repozytorium API (`src/main/resources/db/migration`, np. `V1__init.sql`, `V2__glosy.sql`); pierwsza migracja włącza PostGIS (`CREATE EXTENSION IF NOT EXISTS postgis`),
- migracje wykonują się automatycznie przy starcie API (integracja ze Spring Boot),
- Hibernate tylko sprawdza zgodność schematu (`spring.jpa.hibernate.ddl-auto=validate`).

Liquibase odrzuciliśmy, bo jego główne zalety (niezależność od bazy, rozbudowane formaty) nie mają znaczenia przy jednej bazie PostgreSQL, a zwykły SQL jest dla zespołu najczytelniejszy.

## Consequences

- Schemat zawsze odpowiada wersji kodu, bez ręcznych kroków przy wdrożeniu.
- Zmiany w bazie są przeglądane w pull requestach razem z kodem, a historia migracji jest zapisana w bazie (tabela `flyway_schema_history`).
- Przy dwóch kopiach API Flyway blokuje bazę na czas migracji, więc druga kopia czeka i nie powtarza zmian.
- Wykonanej migracji nie wolno edytować – każda poprawka to nowa migracja; cofnięcie zmiany też wymaga nowej migracji.
- W przyszłości migracje można uruchamiać jako osobny Kubernetes Job przed wdrożeniem nowej wersji API.
