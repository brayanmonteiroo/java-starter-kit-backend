package com.brayanmonteiro.starter.adapters.out.messaging.kafka;

import com.brayanmonteiro.starter.domain.notification.DomainEvent;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/** Envelope JSON publicado no tópico Kafka (consumers usam type + payload). */
public record DomainEventMessage(
        String type,
        Instant occurredAt,
        String actorEmail,
        Long aggregateId,
        String aggregateType,
        Map<String, Object> payload
) {
    public static DomainEventMessage from(DomainEvent event) {
        Map<String, Object> payload = new LinkedHashMap<>();
        if (event instanceof com.brayanmonteiro.starter.domain.notification.events.UserCreatedEvent e) {
            payload.put("name", e.name());
            payload.put("email", e.email());
        } else if (event instanceof com.brayanmonteiro.starter.domain.notification.events.UserUpdatedEvent e) {
            payload.put("name", e.name());
            payload.put("email", e.email());
        } else if (event instanceof com.brayanmonteiro.starter.domain.notification.events.UserDeletedEvent e) {
            payload.put("email", e.email());
        } else if (event instanceof com.brayanmonteiro.starter.domain.notification.events.RoleUpdatedEvent e) {
            payload.put("name", e.name());
        }
        return new DomainEventMessage(
                event.type(),
                event.occurredAt(),
                event.actorEmail(),
                event.aggregateId(),
                event.aggregateType(),
                payload
        );
    }
}
