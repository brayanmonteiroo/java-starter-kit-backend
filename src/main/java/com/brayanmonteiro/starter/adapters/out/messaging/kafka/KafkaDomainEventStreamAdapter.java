package com.brayanmonteiro.starter.adapters.out.messaging.kafka;

import com.brayanmonteiro.starter.domain.notification.DomainEvent;
import com.brayanmonteiro.starter.domain.notification.DomainEventStreamPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaDomainEventStreamAdapter implements DomainEventStreamPort {
    private static final Logger log = LoggerFactory.getLogger(KafkaDomainEventStreamAdapter.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;

    @SuppressWarnings("unchecked")
    public KafkaDomainEventStreamAdapter(KafkaTemplate<?, ?> kafkaTemplate) {
        this.kafkaTemplate = (KafkaTemplate<String, Object>) kafkaTemplate;
    }

    @Override
    public void publish(DomainEvent event) {
        DomainEventMessage message = DomainEventMessage.from(event);
        String key = event.aggregateType() + ":" + event.aggregateId();
        kafkaTemplate.send(KafkaConfig.DOMAIN_EVENTS_TOPIC, key, message);
        log.debug("Evento de domínio publicado: {} key={}", event.type(), key);
    }
}
