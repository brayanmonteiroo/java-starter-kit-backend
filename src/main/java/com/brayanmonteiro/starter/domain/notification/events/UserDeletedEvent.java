package com.brayanmonteiro.starter.domain.notification.events;

import com.brayanmonteiro.starter.domain.notification.DomainEvent;

import java.time.Instant;

public record UserDeletedEvent(
        Long userId,
        String email,
        String actorEmail,
        Instant occurredAt
) implements DomainEvent {
    public static final String TYPE = "user.deleted";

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
