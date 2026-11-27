package com.brayanmonteiro.starter.domain.notification.events;

import com.brayanmonteiro.starter.domain.notification.DomainEvent;

import java.time.Instant;

public record RoleUpdatedEvent(
        Long roleId,
        String name,
        String actorEmail,
        Instant occurredAt
) implements DomainEvent {
    public static final String TYPE = "role.updated";

    @Override
    public String type() {
        return TYPE;
    }

    @Override
    public Long aggregateId() {
        return roleId;
    }

    @Override
    public String aggregateType() {
        return "Role";
    }
}
