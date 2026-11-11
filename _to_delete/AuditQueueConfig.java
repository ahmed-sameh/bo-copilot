package com.bo.audit.config;

import com.bo.common.messaging.Events;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** audit-service listens to EVERY event on the shared exchange ("#"). */
@Configuration
public class AuditQueueConfig {

    public static final String QUEUE = "audit.events";

    @Bean
    public Queue auditQueue() {
        return QueueBuilder.durable(QUEUE).build();
    }

    @Bean
    public Binding auditBinding(Queue auditQueue, TopicExchange boEventsExchange) {
        return BindingBuilder.bind(auditQueue).to(boEventsExchange).with("#");
    }
}
