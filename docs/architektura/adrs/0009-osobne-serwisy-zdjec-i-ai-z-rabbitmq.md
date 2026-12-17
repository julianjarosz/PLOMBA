# 9. Osobne serwisy zdjęć i AI, komunikacja przez RabbitMQ

Date: 2026-12-17

## Status

Accepted

## Context

Dwie grupy zadań w Plombie są cięższe i wolniejsze niż reszta logiki:

- **Zdjęcia** – mieszkańcy wysyłają z telefonów zdjęcia o rozmiarze kilku MB. Każde trzeba zapisać i przetworzyć: miniatury, kompresja, odczyt metadanych (np. lokalizacji). W zgłoszeniu projektu obiecaliśmy, że zdjęcia będą przechowywane i przetwarzane w osobnym komponencie, możliwym do uruchomienia na innym serwerze i połączonym z systemem asynchronicznie przez kolejkę komunikatów.
- **AI** – walidacja i klasyfikacja zgłoszeń, grupowanie podobnych zgłoszeń, nakładka 2D projektu na zdjęcie miejsca. Takie zadanie trwa od kilku sekund wzwyż, a zewnętrzny dostawca modelu może być niedostępny albo ograniczać liczbę zapytań. Najlepsze biblioteki do AI są w Pythonie, a API jest w Javie. Dostawcę chcemy móc wymienić (zewnętrzne API albo własny model).

API działa w dwóch kopiach (zob. ADR 6). Każda kopia musi szybko odpowiadać na zapytania aplikacji, niezależnie od tego, ile zdjęć czeka na przetworzenie.

Rozważane opcje:
1. Wszystko w API – najprostsze wdrożenie, ale ciężkie przetwarzanie spowalnia API, AI musiałoby powstać w Javie, a awaria dostawcy AI wpływa na całe API. Nie spełnia też obietnicy ze zgłoszenia projektu.
2. Osobne serwisy wywoływane synchronicznie przez REST – API czeka na wynik, a awaria albo przeciążenie serwisu od razu zwraca błąd użytkownikowi. Ponawianie, limity czasu i kolejkowanie trzeba pisać samemu.
3. Osobne serwisy z kolejką komunikatów **Apache Kafka** (jak w zgłoszeniu projektu) – rozproszony log zdarzeń z możliwością ponownego odczytu i bardzo dużą przepustowością ([Kafka – Introduction](https://kafka.apache.org/documentation/#introduction)).
4. Osobne serwisy z kolejką komunikatów **RabbitMQ** – broker kolejek zadań: każdą wiadomość obsługuje jeden odbiorca, potwierdza ją po wykonaniu, a nieudane trafiają do osobnej kolejki.

## Decision

- **Serwis zdjęć** (Java, Spring Boot) to osobny kontener. Aplikacje wysyłają do niego zdjęcia bezpośrednio (HTTPS), a on zapisuje je w magazynie plików (MinIO) i przetwarza.
- **Serwis AI** (Python, FastAPI) to osobny kontener z jednym API dla wszystkich funkcji AI. Dostawcy modeli są w nim wymienni: zewnętrzne API albo własny model. Wymiana dostawcy nie zmienia API Plomby.
- API komunikuje się z oboma serwisami **asynchronicznie przez RabbitMQ**: publikuje zadania (przetworzenie zdjęcia, analiza AI), a serwisy odbierają je, wykonują i publikują wyniki. Wiadomości zawierają tylko identyfikatory i parametry, a same pliki serwisy pobierają z MinIO.
- Serwis potwierdza wiadomość (ack) dopiero po wykonaniu zadania ([RabbitMQ – Consumer Acknowledgements](https://www.rabbitmq.com/docs/confirms)). Zadania, które mimo ponowień się nie udają, trafiają do kolejki wiadomości odrzuconych (dead letter queue, [RabbitMQ – Dead Letter Exchanges](https://www.rabbitmq.com/docs/dlx)).

Wybraliśmy RabbitMQ zamiast Kafki, bo potrzebujemy kolejki zadań, a nie strumienia zdarzeń:
- potwierdzanie, ponawianie i kolejka odrzuconych wiadomości są wbudowane,
- nie potrzebujemy ponownego odczytu historii zdarzeń ani przepustowości Kafki,
- RabbitMQ to jeden lekki kontener, co ma znaczenie na serwerze z 8 GB RAM, współdzielonym z resztą usług (zob. ADR 6),
- gotowe biblioteki w obu językach: Spring AMQP w Javie i pika / aio-pika w Pythonie.

## Consequences

- Wysłanie zdjęcia i zgłoszenia nie czeka na przetworzenie ani na AI: użytkownik od razu dostaje odpowiedź, a wynik pojawia się po chwili.
- Awaria albo limit dostawcy AI nie blokują zgłoszeń: zadania czekają w kolejce i wykonują się, gdy dostawca wróci.
- Serwis zdjęć można przenieść na inny serwer albo do chmury: potrzebuje tylko dostępu do RabbitMQ i MinIO.
- Serwis AI w Pythonie korzysta z bibliotek do AI bez wpływu na API w Javie.
- Więcej elementów do uruchomienia, monitorowania i aktualizacji: dwa dodatkowe serwisy i broker. Środowisko lokalne wymaga Docker Compose.
- Wyniki są dostępne z opóźnieniem: aplikacja musi pokazywać stan „w przetwarzaniu” (np. brak miniatury albo wyniku walidacji).
- Ta sama wiadomość może przyjść dwa razy (np. po restarcie serwisu przed potwierdzeniem), więc obsługa zadań musi być idempotentna.
- Format wiadomości to kontrakt między API a serwisami: trzeba go opisać i zmieniać ostrożnie.
- Śledzenie jednego zgłoszenia przez kilka usług jest trudniejsze: każda wiadomość niesie identyfikator zgłoszenia (correlation id), który trafia do logów.
- RabbitMQ to kolejna usługa z danymi (StatefulSet z trwałym wolumenem, zob. ADR 6): kolejki muszą być trwałe, a wiadomości zapisywane na dysku.
- Zmiana względem zgłoszenia projektu (RabbitMQ zamiast Kafki).
