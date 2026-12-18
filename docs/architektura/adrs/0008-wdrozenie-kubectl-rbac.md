# 8. Wdrożenie z Jenkinsa przez kubectl z ograniczonym kontem (RBAC)

Date: 2026-12-17

## Status

Accepted

Uzupełniony przez [10. Rejestr Dockera w Nexusie wystawiony przez Caddy z HTTPS](0010-rejestr-dockera-przez-caddy.md)

## Context

Po zbudowaniu i przetestowaniu nowej wersji pipeline ma ją wdrożyć na klaster k3s na serwerze produkcyjnym (zob. ADR 6). Jenkins działa na innej maszynie (Azure).

Pipeline powinien sam wdrażać nową wersję i pokazywać, czy wdrożenie się udało, a jednocześnie włamanie do Jenkinsa nie może dawać pełnej kontroli nad serwerem produkcyjnym.

Rozważane opcje:
1. SSH na serwer na ograniczonego użytkownika `deploy`.
2. Dostęp Jenkinsa do gniazda Dockera albo konto administratora klastra – w praktyce pełne uprawnienia do serwera ([OWASP – Docker Security Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/Docker_Security_Cheat_Sheet.html)).
3. `kubectl` z ograniczonym kontem w Kubernetesie (ServiceAccount z RBAC).
4. GitOps (np. Argo CD) – klaster sam pobiera nowe wersje z repozytorium, Jenkins nie ma dostępu do klastra.

## Decision

Pipeline wdraża nową wersję sam (**push**), przez **kubectl z ograniczonym kontem**:
- ServiceAccount `jenkins-deployer` z rolą (RBAC) ograniczoną do namespace `plomba` i podmiany obrazów w Deploymentach ([Kubernetes – Using RBAC Authorization](https://kubernetes.io/docs/reference/access-authn-authz/rbac/)),
- dane dostępowe w Jenkins Credentials, nie w repozytorium,
- wdrożenie: `kubectl set image` na obraz z tagiem SHA (zob. ADR 7), a następnie `kubectl rollout status`, żeby pipeline zakończył się błędem, jeśli nowa wersja nie wstanie,
- port API Kubernetesa (6443) otwarty w firewallu tylko dla adresu maszyny CI.

## Consequences

- Wynik wdrożenia widać bezpośrednio w Jenkinsie, razem z buildem i testami.
- Zasada najmniejszych uprawnień: konto Jenkinsa nie może tworzyć ani usuwać zasobów, czytać sekretów ani działać poza namespace `plomba`.
- Port 6443 jest wystawiony do internetu (ograniczony do jednego adresu), a reguła firewalla zależy od statycznego adresu IP maszyny CI.
- Wdrożenia działają tylko przy włączonej maszynie CI.
- Przejście na GitOps jest możliwe później, jeśli zrezygnujemy z dostępu pipeline'u do klastra.
