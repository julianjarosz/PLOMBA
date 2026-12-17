# 6. Produkcja w Kubernetesie (k3s) na własnym serwerze VPS

Date: 2026-12-17

## Status

Accepted

## Context

Aplikacja potrzebuje środowiska produkcyjnego dostępnego cały czas. Maszyna CI w Azure jest wyłączana poza pracą zespołu (zob. ADR 3), więc produkcja nie może na niej działać.

Wymagania wobec produkcji:
- aktualizacja API bez przerwy w działaniu,
- automatyczny restart usług po awarii,
- oddzielenie produkcji od narzędzi CI (bezpieczeństwo i zasoby),
- niski koszt.

Rozważane opcje:
1. Docker Compose na serwerze VPS (z wdrożeniem przez SSH albo okresowe `docker compose pull`) – proste i lekkie, ale restart kontenera oznacza krótką przerwę i brak automatycznego cofnięcia nieudanej wersji.
2. Pełny klaster Kubernetes na kilku serwerach – wysoka dostępność, ale wysoki koszt i złożoność.
3. Jednowęzłowy klaster k3s (lekka dystrybucja Kubernetesa) na serwerze VPS.

## Decision

Produkcja działa w **jednowęzłowym klastrze k3s** na serwerze VPS w OVH (4 vCPU, 8 GB RAM), osobno od CI:
- **Ingress Traefik** (wbudowany w k3s) z cert-managerem jest jedynym punktem wejścia z internetu: HTTPS (Let's Encrypt), routing domen, limit rozmiaru plików,
- usługi Plomby w namespace `plomba`; **NetworkPolicy** dopuszcza ruch do bazy, kolejki i magazynu plików tylko z usług Plomby,
- **API jako Deployment w dwóch kopiach** z aktualizacją po kolei (rolling update); Serwis zdjęć, Serwis AI i serwer plików panelu jako Deploymenty,
- PostgreSQL, RabbitMQ i MinIO jako **StatefulSety z trwałymi wolumenami**,
- firewall serwera (ufw, fail2ban): otwarte porty 22, 80, 443 oraz 6443 tylko dla adresu maszyny CI.

## Consequences

- Wdrożenie nowej wersji API bez przerwy w działaniu, automatyczny restart po awarii, a nowa wersja, która nie przejdzie testu gotowości, nie zastąpi starej.
- Produkcja jest oddzielona od CI: włamanie do Jenkinsa ani ciężki build nie wpływają bezpośrednio na aplikację.
- Wykorzystujemy Kubernetesa poznanego na przedmiocie, a ścieżka rozwoju jest prosta: kolejne serwery dołączają do klastra jako węzły.
- Jeden węzeł to jeden punkt awarii: dwie kopie API chronią przed awarią aplikacji, ale nie przed awarią serwera.
- k3s zużywa część pamięci serwera, więc każda usługa musi mieć ustawione limity zasobów (`resources.requests` i `limits`).
- Większa złożoność niż Docker Compose: manifesty Kubernetes, Ingress, NetworkPolicy, trwałe wolumeny.
- Dane w trwałych wolumenach wymagają kopii zapasowych poza serwerem.
