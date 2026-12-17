# 4. Aplikacja mobilna w React Native z Expo

Date: 2026-12-17

## Status

Accepted

## Context

W zgłoszeniu projektu zakładaliśmy frontend jako aplikację webową w React. Podstawowa funkcja dla mieszkańca to jednak zgłoszenie ze zdjęciem zrobionym na miejscu i z lokalizacją. Aplikacja musi więc wygodnie korzystać z aparatu, galerii i GPS telefonu.

Zespół zna React i TypeScript, a wszyscy testują na iPhone'ach.

Rozważane opcje:
1. Aplikacja webowa / PWA w React – jedna aplikacja dla wszystkich, ale ograniczony i niespójny dostęp do aparatu i funkcji telefonu w przeglądarce, zwłaszcza na iOS.
2. Natywne aplikacje (Swift i Kotlin) – pełny dostęp do telefonu, ale dwa osobne kody i nowe języki dla zespołu.
3. React Native z Expo – jeden kod w TypeScript na iOS i Androida, gotowe moduły do aparatu, galerii i lokalizacji.

## Decision

Aplikacja dla mieszkańców powstaje w **React Native z Expo** (TypeScript). Jest to jedyny kanał mieszkańca: zgłoszenia, głosowanie, projekty, status.

Panel administratora i zarządcy przestrzeni zostaje **aplikacją webową w React**, bo te role pracują głównie przy komputerze.

## Consequences

- Wykorzystujemy znajomość React i TypeScript, a jeden kod działa na iOS i Androidzie.
- Aparat, galeria i lokalizacja przez moduły Expo; teksty zgód systemowych (aparat, zdjęcia, lokalizacja) trzeba zdefiniować w konfiguracji aplikacji.
- Szybkie demo na telefonach przez Expo Go, bez publikacji w sklepach.
- Moduły natywne spoza Expo (np. natywne logowanie Google) i powiadomienia push wymagają własnego builda; na iPhone'ach – Maca albo płatnego konta Apple (zob. ADR 2).
- Dwa frontendy (mobilny i webowy) do utrzymania, oba korzystające z tego samego API.
- Zmiana względem zgłoszenia projektu (frontend tylko webowy).
