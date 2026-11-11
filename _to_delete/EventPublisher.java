package com.bo.common.messaging;

import com.bo.common.web.CorrelationId;
import org.slf4j.MDC;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

/** Publishes an event to the shared topic exchange, stamped with the current correlation ID. */
public class EventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final String source;

    public EventPublisher(RabbitTemplate rabbitTemplate, String source) {
        this.rabbitTemplate = rabbitTemplate;
        this.source = source;
    }

    public <T> EventEnvelope<T> publish(String routingKey, T payload) {
        EventEnvelope<T> envelope = EventEnvelope.of(routingKey, source, MDC.get(CorrelationId.MDC_KEY), payload);
        rabbitTemplate.convertAndSend(Events.EXCHANGE, routingKey, envelope);
        return envelope;
    }
}
