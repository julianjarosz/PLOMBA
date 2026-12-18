# 10. Rejestr Dockera w Nexusie wystawiony przez Caddy z HTTPS

Date: 2026-12-18

## Status

Accepted

Uzupełnia [7. Obrazy Dockera w Nexusie, oznaczone SHA commita](0007-rejestr-obrazow-nexus.md) i [8. Wdrożenie z Jenkinsa przez kubectl z ograniczonym kontem (RBAC)](0008-wdrozenie-kubectl-rbac.md).

## Context

ADR 7 zakłada, że k3s na serwerze OVH pobiera obrazy z repozytorium Dockera w Nexusie przez HTTPS. Nexus na maszynie CI w Azure nasłuchuje tylko lokalnie (`127.0.0.1:8081`) i nie ma certyfikatu. Maszyna CI ma nazwę DNS `plomba-dev.austriaeast.cloudapp.azure.com`, ale nie ma reverse proxy.

Do zbudowania obrazu Jenkins (kontener) potrzebuje dostępu do Dockera.

Rozważane opcje dla HTTPS:
1. **Caddy** jako reverse proxy w Docker Compose obok Nexusa - sam zdobywa i odnawia certyfikat Let's Encrypt.
2. Rejestr obrazów w k3s na serwerze OVH za istniejącym Traefikiem – bez nowego elementu, ale zmienia decyzję z ADR 7.

Rozważane opcje budowania obrazu w Jenkinsie:
1. Socket Dockera maszyny CI podpięty do kontenera Jenkinsa.

## Decision

- **Caddy** w osobnym Compose (`caddy/`), w sieci `plomba-ci`, wystawia **tylko** repozytorium `docker-hosted` z Nexusa (port 8083) pod adresem `plomba-dev.austriaeast.cloudapp.azure.com`.
- Zapora Azure: port **443** tylko dla serwera OVH i samej maszyny CI (Jenkins wysyła obrazy pod publiczny adres), port **80** dla wszystkich – tylko weryfikacja Let's Encrypt i przekierowanie na HTTPS. Panele Jenkinsa i Nexusa nadal tylko przez tunel SSH.
- Konta w Nexusie: `jenkins` z rolą `docker-push` (wysyłanie obrazów), `k3s-pull` z rolą `docker-pull` (tylko odczyt, login w `registries.yaml` na serwerze OVH). Repozytorium bez dostępu anonimowego, z wyłączonym nadpisywaniem tagów.
- Jenkins buduje obrazy przez **socket Dockera maszyny CI** i ma w obrazie `docker` CLI oraz `kubectl` w wersji klastra.

## Consequences

- Nowy element w widoku wdrożenia C4 (Caddy) i reguły zapory w Azure do utrzymania.
- Dostęp do socketu Dockera daje Jenkinsowi w praktyce uprawnienia roota na maszynie CI. Akceptujemy to, bo maszyna służy wyłącznie do CI, a buildy uruchamiane są tylko dla zrecenzowanego kodu z `main`.
- Nowe wdrożenie wymaga włączonej maszyny CI. Działająca produkcja jej nie potrzebuje: jednowęzłowy k3s trzyma pobrane obrazy lokalnie (`imagePullPolicy: IfNotPresent`).
- Gdy maszyna CI przeniesie się na inny serwer (np. VPS), zmienia się tylko adres rejestru (`REGISTRY_HOST`, `registries.yaml`, obraz w `k8s/20-api.yaml`).
