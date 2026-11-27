package com.brayanmonteiro.starter.domain.notification;

import java.time.Instant;

public interface DomainEvent {
    String type();

    Instant occurredAt();

    String actorEmail();

    Long aggregateId();

    String aggregateType();
}
