package com.brayanmonteiro.starter.adapters.in.messaging.kafka;

import com.brayanmonteiro.starter.adapters.out.messaging.kafka.DomainEventMessage;
import com.brayanmonteiro.starter.adapters.out.messaging.kafka.KafkaConfig;
import com.brayanmonteiro.starter.domain.activity.ActivityFeedItem;
import com.brayanmonteiro.starter.domain.activity.ActivityFeedRepositoryPort;
import com.brayanmonteiro.starter.domain.notification.events.RoleUpdatedEvent;
import com.brayanmonteiro.starter.domain.notification.events.UserCreatedEvent;
import com.brayanmonteiro.starter.domain.notification.events.UserDeletedEvent;
import com.brayanmonteiro.starter.domain.notification.events.UserUpdatedEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class ActivityFeedProjector {
    private static final Logger log = LoggerFactory.getLogger(ActivityFeedProjector.class);

    private final ActivityFeedRepositoryPort feed;

    public ActivityFeedProjector(ActivityFeedRepositoryPort feed) {
        this.feed = feed;
    }

    @KafkaListener(
            topics = KafkaConfig.DOMAIN_EVENTS_TOPIC,
            groupId = "starter-activity-feed",
            properties = {
                    "spring.json.value.default.type=com.brayanmonteiro.starter.adapters.out.messaging.kafka.DomainEventMessage"
            }
    )
    public void onDomainEvent(DomainEventMessage message) {
        String title = titleFor(message.type());
        String body = bodyFor(message);
        feed.save(ActivityFeedItem.create(
                message.type(),
                title,
                body,
                message.actorEmail(),
                message.occurredAt()
        ));
        log.debug("Activity feed: {} — {}", message.type(), title);
    }

    private static String titleFor(String type) {
        return switch (type) {
            case UserCreatedEvent.TYPE -> "Usuário criado";
            case UserUpdatedEvent.TYPE -> "Usuário atualizado";
            case UserDeletedEvent.TYPE -> "Usuário excluído";
            case RoleUpdatedEvent.TYPE -> "Perfil atualizado";
            default -> "Evento: " + type;
        };
    }

    private static String bodyFor(DomainEventMessage message) {
        Map<String, Object> payload = message.payload() == null ? Map.of() : message.payload();
        Object email = payload.get("email");
        Object name = payload.get("name");
        return switch (message.type()) {
            case UserCreatedEvent.TYPE, UserUpdatedEvent.TYPE ->
                    "%s (%s)".formatted(str(name), str(email));
            case UserDeletedEvent.TYPE -> str(email);
            case RoleUpdatedEvent.TYPE -> str(name);
            default -> message.aggregateType() + " #" + message.aggregateId();
        };
    }

    private static String str(Object value) {
        return value == null ? "—" : String.valueOf(value);
    }
}
