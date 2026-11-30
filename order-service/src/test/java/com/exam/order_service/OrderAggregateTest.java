package com.exam.order_service;

import static com.exam.order_service.Api.OrderStatus.*;

import java.util.List;
import org.axonframework.test.aggregate.AggregateTestFixture;
import org.axonframework.test.aggregate.FixtureConfiguration;
import org.junit.jupiter.api.Test;

class OrderAggregateTest {
    private final FixtureConfiguration<OrderAggregate> fx = new AggregateTestFixture<>(OrderAggregate.class);
    private final Api.OrderCreated created = new Api.OrderCreated("o1", "c1", "2026-11-30", "2026-12-05", "Casablanca",
            List.of(new xxxxApi.Line("p1", 2, 10, 0)));

    @Test void cannotShipAnOrderThatIsOnlyCreated() {
        fx.given(created).when(new Api.ChangeStatus("o1", SHIPPED)).expectException(IllegalStateException.class);
    }

    @Test void activatingEmitsAnEvent() {
        fx.given(created).when(new Api.ChangeStatus("o1", ACTIVATED)).expectEvents(new Api.OrderStatusChanged("o1", ACTIVATED));
    }

    @Test void emptyOrderIsRejected() {
        fx.givenNoPriorActivity().when(new Api.CreateOrder("o2", "c1", "x", "2026-12-05", List.of()))
          .expectException(IllegalArgumentException.class);
    }
}