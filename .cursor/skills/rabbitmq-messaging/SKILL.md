---
name: rabbitmq-messaging
description: Exchanges, filas e eventos de domínio via RabbitMQ.
---

# rabbitmq-messaging

Siga as convenções em AGENTS.md e a estrutura de pacotes existente.

## Papel

- Work queues: e-mail (`starter.mail`) e bulk delete (`starter.users.bulk-delete`).
- Event stream multi-consumer → use **Kafka** (`kafka-messaging`), não Rabbit.
