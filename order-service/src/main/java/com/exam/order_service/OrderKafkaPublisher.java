package com.exam.order_service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(name = "app.kafka.enabled", havingValue = "true")
@ProcessingGroup("order-kafka")
public class OrderKafkaPublisher {
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper mapper;

    public OrderKafkaPublisher(KafkaTemplate<String, String> kafka, ObjectMapper mapper) {
        this.kafka = kafka; this.mapper = mapper;
    }

    @EventHandler
    public void on(Api.OrderCreated e) throws Exception {
        kafka.send("orders", e.id(), mapper.writeValueAsString(Map.of("orderId", e.id(), "total", Api.total(e.lines()))));
    }
}