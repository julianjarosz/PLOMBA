# 3. Środowisko CI na maszynie wirtualnej w Azure

Date: 2026-12-17

## Status

Accepted

## Context

Zespół potrzebuje wspólnego środowiska ciągłej integracji: Jenkinsa (budowanie, testy, kontrola formatowania, pokrycie kodu) i Nexusa (biblioteki i wersje aplikacji). Konfiguracja obu narzędzi jest w repozytorium: pliki Docker Compose, Jenkins Configuration as Code (JCasC), hasła poza repozytorium w pliku `.env`.

Uruchamianie Jenkinsa i Nexusa na laptopach członków zespołu nie daje wspólnej historii buildów ani wspólnego repozytorium artefaktów.

## Decision

Jenkins i Nexus działają na maszynie wirtualnej w Azure, uruchamiane z plików w repozytorium (`docker compose up`).

- Porty Jenkinsa i Nexusa są przypięte do `127.0.0.1`, a zespół łączy się przez tunel SSH (każda osoba ma własny klucz).
- Maszyna jest włączana na czas pracy zespołu i wyłączana poza nim, żeby oszczędzać kredyty Azure.

## Consequences

- Jedno wspólne środowisko CI dla całego zespołu, a dzięki konfiguracji w repozytorium można je odtworzyć na innej maszynie kilkoma poleceniami.
- Panele Jenkinsa i Nexusa nie są wystawione do internetu.
- Maszynę trzeba ręcznie włączać i wyłączać, a zużycie kredytów trzeba pilnować.
- Gdy maszyna jest wyłączona, nie ma buildów ani wdrożeń. Jenkins sprawdza repozytorium okresowo (Poll SCM), więc po włączeniu nadrabia zaległe zmiany. Webhooki z GitHuba nie działają, bo Jenkins nie jest dostępny z internetu.
- Aplikacja produkcyjna nie działa na tej maszynie, więc jej wyłączenie nie wpływa na użytkowników (zob. ADR dotyczące wdrożenia).
