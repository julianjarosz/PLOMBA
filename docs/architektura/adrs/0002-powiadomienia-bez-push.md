# 2. Powiadomienia e-mail i w aplikacji zamiast push

Date: 2026-12-17

## Status

Accepted

## Context

Mieszkańcy powinni wiedzieć o zmianie statusu swoich zgłoszeń i projektów (próg głosów, weryfikacja, zgoda zarządcy, realizacja).

Aplikacja mobilna powstaje w React Native z Expo. Powiadomienia push dostarczają wyłącznie usługi systemowe (APNs na iOS, FCM na Androidzie). Wymaga to:
- własnego builda aplikacji 
- na iOS klucza do powiadomień od Apple, czyli płatnego konta w Apple Developer Program.

Prawie cały zespół testuje aplikację na iPhone'ach, więc bez płatnego konta nie pokażemy push na demo.

Rozważane opcje:
1. Powiadomienia push przez Expo Push Service.
2. Tylko e-mail.
3. E-mail oraz powiadomienia w aplikacji.

## Decision

W pierwszej wersji:
- **e-mail o zmianie statusu** (komponent „Powiadomienia e-mail” w API),
- **powiadomienia w aplikacji**: lista zmian i oznaczenie przy zakładce „Moje”, pobierane z API przy otwarciu aplikacji.

Powiadomienia push odkładamy na później.

## Consequences

- Brak kosztów i działa w Expo Go, więc da się to pokazać na demo.
- Użytkownik nie dostaje powiadomienia na ekran blokady – dowiaduje się o zmianie z maila albo po otwarciu aplikacji.
- Push można dodać później bez zmiany architektury: nowy komponent w API, Expo Push Service jako system zewnętrzny i zapisywanie tokenów urządzeń przy koncie użytkownika.
