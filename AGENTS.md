# Java Starter Kit Backend — Agent Guide

## Stack pinada

- Java 25 LTS
- Spring Boot 4.1.x (GA; sem RC)
- Spring Security 7, Spring Data JPA / Hibernate 7, Jackson 3, JUnit 6
- PostgreSQL + Flyway, Redis, RabbitMQ, Kafka (KRaft), Mail (Mailpit em dev)
- springdoc OpenAPI

## Mensageria (papéis fixos)

| Tecnologia | Usar para | Não usar para |
|---|---|---|
| **Postgres `audits`** | Trilha de auditoria síncrona | — |
| **RabbitMQ** | Jobs: e-mail (`starter.mail`) + bulk delete (`starter.users.bulk-delete`) | Event stream multi-consumer |
| **Kafka** | Domain events (`starter.domain.events`) → feed + métricas Redis | Fila de job/bulk |

## Arquitetura hexagonal (obrigatória)

- `domain` — entidades, eventos, ports (interfaces). **Sem** Spring/JPA.
- `application` — use cases (`@Service`). Orquestra domínio + ports.
- `adapters.in` — controllers REST, filters JWT, listeners Rabbit/Kafka.
- `adapters.out` — JPA, SMTP, Rabbit/Kafka publishers, bcrypt/JWT, clock.
- Controllers finos: validam DTO e chamam use case. Sem regra de negócio.

## Comandos

```bash
./mvnw -DskipTests compile
./mvnw test
docker compose -f compose.dev.yaml up --build -d
docker compose -f compose.dev.yaml up --build --watch   # live rebuild (docs.docker.com/guides/java)
./bin/seed              # re-seed demos sem rebuild (API no ar)
./bin/seed 5000
```

Dockerfile: stages `deps` → `package` → `extract` → `development` | `final` (guia Docker Java). Compose de dev usa `target: development` + porta JDWP `8000`.

## Convenções

- Respostas e mensagens de erro de domínio em português quando voltadas ao usuário.
- Commits: Conventional Commits em português (regra do usuário).
- Não misturar MVC anêmico no núcleo: sem “Service gordão” no controller.
- E-mail sempre via fila Rabbit (`DomainEventPublisherPort`), nunca SMTP no request HTTP.
- Eventos de domínio admin via Kafka (`DomainEventStreamPort`); auditoria Postgres permanece síncrona.

## Skills

Ative a skill correspondente ao domínio da tarefa (hexagonal, JWT, Rabbit, Kafka, Flyway, Testcontainers).
