package com.brayanmonteiro.starter.adapters.in.messaging.kafka;

import com.brayanmonteiro.starter.adapters.out.messaging.kafka.DomainEventMessage;
import com.brayanmonteiro.starter.adapters.out.messaging.kafka.KafkaConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class DomainEventMetricsListener {
    private static final Logger log = LoggerFactory.getLogger(DomainEventMetricsListener.class);
    public static final String KEY_PREFIX = "metrics:events:";

    private final StringRedisTemplate redis;

    public DomainEventMetricsListener(StringRedisTemplate redis) {
        this.redis = redis;
    }

    @KafkaListener(
            topics = KafkaConfig.DOMAIN_EVENTS_TOPIC,
            groupId = "starter-metrics",
            properties = {
                    "spring.json.value.default.type=com.brayanmonteiro.starter.adapters.out.messaging.kafka.DomainEventMessage"
            }
    )
    public void onDomainEvent(DomainEventMessage message) {
        String key = KEY_PREFIX + message.type();
        Long count = redis.opsForValue().increment(key);
        log.debug("Métrica {} = {}", key, count);
    }
}
