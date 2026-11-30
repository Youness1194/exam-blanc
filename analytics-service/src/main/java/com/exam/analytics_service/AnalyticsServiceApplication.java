package com.exam.analytics_service;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.*;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.support.serializer.JsonSerde;

@SpringBootApplication
@EnableKafkaStreams
public class AnalyticsServiceApplication {
    private static final ObjectMapper JSON = new ObjectMapper();

    public static void main(String[] args) { SpringApplication.run(AnalyticsServiceApplication.class, args); }

    @Bean NewTopic orders() { return TopicBuilder.name("orders").build(); }

    @Bean
    public KStream<String, String> ordersStream(StreamsBuilder builder, Analytics store) {
        KStream<String, String> orders = builder.stream("orders", Consumed.with(Serdes.String(), Serdes.String()));
        orders.mapValues(v -> {
                try { return JSON.readTree(v).get("total").asDouble(); } catch (Exception e) { return 0.0; }
            })
            .groupBy((k, v) -> "all", Grouped.with(Serdes.String(), Serdes.Double()))
            .windowedBy(TimeWindows.ofSizeWithNoGrace(Duration.ofSeconds(5)))
            .aggregate(() -> new Analytics.Stats(0, 0),
                       (k, v, agg) -> new Analytics.Stats(agg.count() + 1, agg.total() + v),
                       Materialized.with(Serdes.String(), new JsonSerde<>(Analytics.Stats.class)))
            .toStream()
            .foreach((window, stats) -> store.push(window.window().start(), stats));
        return orders;
    }
}