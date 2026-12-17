# 1. Role w systemie

Date: 2026-12-17

## Status

Accepted

## Context

Plomba łączy osoby, które zgłaszają uszczerbki i głosują, osoby proponujące projekty artystyczne oraz osoby podejmujące decyzje: techniczne (dotyczące aplikacji) i prawne (zgody na działania w przestrzeni miejskiej).

W zgłoszeniu projektu zakładaliśmy osobną, weryfikowaną rolę artysty (np. studenci ASP, weryfikacja legitymacją lub portfolio). Taka rola zamyka jednak możliwość proponowania projektów przed większością mieszkańców i wymaga osobnego procesu weryfikacji.

Trzeba też rozstrzygnąć, kto zarządza aplikacją, a kto ma uprawnienia prawne do wydawania zgód na realizację w danym miejscu.

Rozważane opcje:
1. Osobna, weryfikowana rola artysty.
2. Każdy mieszkaniec może proponować projekty.
3. Jedna rola „zarządzająca” łącząca administrację aplikacją i zgody prawne.
4. Osobne role: administrator (aplikacja) i zarządca przestrzeni (zgody).

## Decision

System ma trzy role:

- **Mieszkaniec** – zgłasza miejsca ze zdjęciem i lokalizacją, głosuje, proponuje projekty artystyczne, dokumentuje realizację, śledzi status. Nie ma osobnej roli artysty: każdy mieszkaniec może zaproponować projekt.
- **Administrator** – zarządza aplikacją: weryfikuje zgłoszenia, które przekroczyły próg głosów, koryguje treści, zarządza użytkownikami. Nie wydaje decyzji prawnych.
- **Zarządca przestrzeni** – ma uprawnienia prawne: wydaje zgody na realizację projektów i określa dozwolone działania w lokalizacjach. Nie zarządza aplikacją.

Wybraliśmy opcje 2 i 4: nie ograniczamy udziału społeczności, a odpowiedzialność techniczną oddzielamy od prawnej.

## Consequences

- Większy udział społeczności: projekt może zaproponować każdy, nie tylko zweryfikowani artyści.
- Prostszy model kont i brak procesu weryfikacji artystów.
- Brak gwarancji kompetencji autora projektu. Równoważą to: głosowanie mieszkańców, weryfikacja administratora i zgoda zarządcy przestrzeni przed realizacją.
- Jasny podział odpowiedzialności: zarządca nie potrzebuje uprawnień administracyjnych w aplikacji, a administrator nie podejmuje decyzji prawnych.
- Wyróżnianie artystów można dodać później bez zmiany ról, np. jako odznakę lub portfolio w profilu.
