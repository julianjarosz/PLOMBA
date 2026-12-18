# 7. Obrazy Dockera w Nexusie, oznaczone SHA commita

Date: 2026-12-17

## Status

Accepted

Uzupełniony przez [10. Rejestr Dockera w Nexusie wystawiony przez Caddy z HTTPS](0010-rejestr-dockera-przez-caddy.md)

## Context

Kubernetes uruchamia obrazy Dockera, które pobiera z rejestru ([Kubernetes – Images](https://kubernetes.io/docs/concepts/containers/images/)). Obrazy API, Serwisu zdjęć i Serwisu AI trzeba gdzieś budować i przechowywać.

Nexus na maszynie CI już przechowuje biblioteki i wersje `.jar`. Maszyna CI bywa wyłączona, a Nexus jest teraz dostępny tylko przez tunel SSH.

Rozważane opcje:
1. Repozytorium Dockera w Nexusie (hosted) – wszystkie artefakty w jednym miejscu.
2. GitHub Container Registry – zawsze dostępny, bez wystawiania maszyny CI, ale artefakty w dwóch miejscach.
3. Budowanie obrazu na serwerze produkcyjnym z `.jar` pobranego z Nexusa – odrzucone: łamie zasadę „zbuduj raz, wdrażaj wszędzie” ([The Twelve-Factor App – Build, release, run](https://12factor.net/build-release-run)), wymaga narzędzi do budowania na produkcji i nie obejmuje Serwisu AI w Pythonie.

## Decision

- Jenkins buduje obraz **raz**, w CI, i wysyła go do **repozytorium Dockera w Nexusie** ([Sonatype – Hosted Repository for Docker](https://help.sonatype.com/en/hosted-repository-for-docker.html)).
- Obraz ma tag z **SHA commita** (np. `api:3f9c2ab`); na produkcję wdrażamy zawsze konkretny tag, nigdy `latest`.
- Repozytorium Dockera w Nexusie jest dostępne przez **HTTPS** i tylko z adresu serwera produkcyjnego; maszyna CI ma statyczny publiczny adres IP.
- k3s pobiera obrazy z Nexusa z loginem zapisanym w `registries.yaml` ([K3s – Private Registry Configuration](https://docs.k3s.io/installation/private-registry)).

## Consequences

- Wszystkie artefakty (biblioteki, `.jar`, obrazy) w jednym miejscu, z jednymi uprawnieniami i historią wersji.
- Wiadomo dokładnie, która wersja działa na produkcji, a powrót do poprzedniej to wdrożenie starszego tagu.
- Przy tagu innym niż `latest` Kubernetes domyślnie używa obrazu zapisanego na serwerze (`IfNotPresent`), więc restart kontenera nie wymaga dostępu do Nexusa – produkcja działa przy wyłączonej maszynie CI. Dokumentacja Kubernetesa zaleca też unikanie `latest` na produkcji.
- Trzeba wystawić repozytorium Dockera z Nexusa przez HTTPS, ograniczyć do niego dostęp i opłacić statyczny adres IP w Azure.
- Wdrożenie nowego obrazu wymaga włączonej maszyny CI – akceptowalne, bo wdrożenia i tak wykonuje pipeline na tej maszynie.
