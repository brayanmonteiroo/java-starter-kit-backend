package com.brayanmonteiro.starter.domain.notification;

public interface DomainEventStreamPort {
    void publish(DomainEvent event);
}
