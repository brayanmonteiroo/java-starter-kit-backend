package com.brayanmonteiro.starter.domain.notification.events;

import com.brayanmonteiro.starter.domain.notification.DomainEvent;

import java.time.Instant;

public record UserCreatedEvent(
        Long userId,
        String name,
        String email,
        String actorEmail,
        Instant occurredAt
) implements DomainEvent {
    public static final String TYPE = "user.created";

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    public Long aggregateId() {
        return userId;
    }

    @Override
    public String aggregateType() {
        return "User";
    }
}
