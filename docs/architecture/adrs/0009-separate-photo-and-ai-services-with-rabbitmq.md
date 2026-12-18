# 9. Separate Photo and AI Services Communicating via RabbitMQ

Date: 2026-12-17

## Status

Accepted

## Context

Two workloads in Plomba are significantly heavier and slower than standard CRUD requests:

- **Photos** — citizens upload multi-MB photos from phones that must be stored and processed (thumbnails, compression, metadata extraction). Our project proposal committed to handling photo storage and processing in a separate, independently deployable component connected asynchronously via a message queue.
- **AI** — report validation and classification, grouping similar reports, and 2D project overlay onto place photos. These tasks take several seconds and may depend on rate-limited or external AI providers. The best AI ecosystem is Python, whereas the core API is Java. Providers must be swappable (external API or self-hosted model).

The API runs as two replicas (see ADR 6) and must stay responsive regardless of how many photos or AI jobs are queued.

Options considered:
1. Everything inside the core API — simplest deployment, but heavy workloads slow down API requests, forces AI into Java, and breaks our proposal commitment.
2. Separate services called synchronously over REST — API blocks waiting for results, and downstream outages immediately fail user requests.
3. Separate services with **Apache Kafka** (mentioned in the initial proposal) — distributed event log built for replay and very high throughput ([Kafka Introduction](https://kafka.apache.org/documentation/#introduction)).
4. Separate services with **RabbitMQ** — task queue broker with per-message acknowledgements, retries, and dead-letter queues.

## Decision

- **Photo Service** (Java, Spring Boot) is a separate container. Clients upload/download photos directly over HTTPS; the service stores files in S3-compatible object storage (MinIO) and processes them.
- **AI Service** (Python, FastAPI) is a separate container exposing a unified interface for all AI features with swappable model providers.
- The core API communicates with both services **asynchronously via RabbitMQ**: it publishes jobs (photo processing, AI analysis) with IDs/parameters, and services fetch binaries from MinIO and publish results back.
- Consumers acknowledge messages only after completion ([RabbitMQ Confirms](https://www.rabbitmq.com/docs/confirms)); repeatedly failing jobs route to a dead-letter queue ([RabbitMQ DLX](https://www.rabbitmq.com/docs/dlx)).

We chose RabbitMQ over Kafka because we need a lightweight task queue, not an event stream: built-in acks/retries/DLQ, smaller memory footprint on an 8 GB RAM VPS (see ADR 6), and mature clients in both Java (Spring AMQP) and Python (`pika` / `aio-pika`).

## Consequences

- Submitting a report or photo returns immediately without waiting for thumbnails or AI inference.
- External AI rate limits or outages do not block user submissions; jobs wait in the queue.
- The Photo Service can be moved to another host or cloud with only RabbitMQ and MinIO access.
- More moving parts to run and monitor locally (Docker Compose) and in k3s.
- Results arrive asynchronously: the UI must display a "processing" state until thumbnails/AI outputs are ready.
- Message handlers must be idempotent (at-least-once delivery), message schemas act as an inter-service contract, and correlation IDs are needed for tracing.
- RabbitMQ requires a persistent StatefulSet volume (see ADR 6).
- Change compared to the initial project proposal (RabbitMQ instead of Kafka).
