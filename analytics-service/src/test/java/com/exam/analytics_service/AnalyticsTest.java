package com.exam.analytics_service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Properties;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TopologyTestDriver;
import org.junit.jupiter.api.Test;

class AnalyticsTest {
    @Test
    void countsAndSumsPerFiveSecondWindow() {
        var store = new Analytics();
        var builder = new StreamsBuilder();
        new AnalyticsServiceApplication().ordersStream(builder, store);
        var props = new Properties();
        props.put(StreamsConfig.APPLICATION_ID_CONFIG, "test");
        props.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "dummy:1234");
        props.put("statestore.cache.max.bytes", 0);
        try (var driver = new TopologyTestDriver(builder.build(), props)) {
            var in = driver.createInputTopic("orders", new StringSerializer(), new StringSerializer());
            in.pipeInput("1", "{\"orderId\":\"1\",\"total\":10.0}", 1000L);
            in.pipeInput("2", "{\"orderId\":\"2\",\"total\":5.5}", 2000L);
            in.pipeInput("3", "{\"orderId\":\"3\",\"total\":4.0}", 6000L);
        }
        assertEquals(new Analytics.Stats(2, 15.5), store.windows().get(0L));
        assertEquals(new Analytics.Stats(1, 4.0), store.windows().get(5000L));
    }
}