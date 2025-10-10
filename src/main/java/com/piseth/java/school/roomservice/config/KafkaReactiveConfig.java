// src/main/java/com/piseth/java/school/roomservice/config/KafkaReactiveConfig.java
package com.piseth.java.school.roomservice.config;

import java.util.Map;
import java.util.List;

import org.springframework.boot.autoconfigure.kafka.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.core.reactive.ReactiveKafkaConsumerTemplate;

import reactor.kafka.receiver.ReceiverOptions;

@Configuration
public class KafkaReactiveConfig {

    @Bean
    public ReactiveKafkaConsumerTemplate<String, Object> reactiveKafkaConsumerTemplate(
            final KafkaProperties properties,
            final Topics topics) {

        final Map<String, Object> consumerProps = properties.buildConsumerProperties();

        ReceiverOptions<String, Object> receiverOptions = ReceiverOptions.<String, Object>create(consumerProps)
            // subscribe here (so consumer.receiveAutoAck() can be no-arg)
            .subscription(List.of(topics.getRoomEvents()));

        return new ReactiveKafkaConsumerTemplate<>(receiverOptions);
    }
}
