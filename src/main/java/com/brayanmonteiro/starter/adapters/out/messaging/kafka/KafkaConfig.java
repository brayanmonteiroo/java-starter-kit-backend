package com.brayanmonteiro.starter.adapters.out.messaging.kafka;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {
    public static final String DOMAIN_EVENTS_TOPIC = "starter.domain.events";

    @Bean
    NewTopic domainEventsTopic(
            @Value("${app.kafka.domain-events-partitions:1}") int partitions
    ) {
        return TopicBuilder.name(DOMAIN_EVENTS_TOPIC)
                .partitions(partitions)
                .replicas(1)
                .build();
    }
}
