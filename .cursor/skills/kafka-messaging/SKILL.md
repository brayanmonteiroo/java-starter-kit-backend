---
name: kafka-messaging
description: Eventos de domínio via Kafka (stream multi-consumer); não usar para jobs/bulk.
---

# kafka-messaging

## Papel

- **Kafka** = log de eventos de domínio (`starter.domain.events`) com vários consumer groups.
- **RabbitMQ** = work queues (e-mail, bulk delete). Não misturar.

## Fluxo

1. Use case persiste + `AuditService.record` (Postgres).
2. Publica via `DomainEventStreamPort` → `KafkaDomainEventStreamAdapter`.
3. Consumers independentes:
   - `starter-activity-feed` → tabela `activity_feed`
   - `starter-metrics` → Redis `metrics:events:{type}`

## Pacotes

- Port/eventos: `domain.notification` / `domain.notification.events`
- Adapter out: `adapters.out.messaging.kafka`
- Consumers: `adapters.in.messaging.kafka`

## Infra

Compose: serviço `kafka` (KRaft) + `kafka-ui` (:8082). Env: `KAFKA_BOOTSTRAP_SERVERS`.
