package com.exam.order_service;

import static com.exam.order_service.Api.OrderStatus.*;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

import com.exam.order_service.Api.OrderStatus;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

@Aggregate
public class OrderAggregate {
    private static final Map<OrderStatus, Set<OrderStatus>> NEXT = Map.of(
        CREATED, EnumSet.of(ACTIVATED, ABANDONED),
        ACTIVATED, EnumSet.of(IN_PREPARATION, ABANDONED),
        IN_PREPARATION, EnumSet.of(SHIPPED),
        SHIPPED, EnumSet.of(DELIVERED));

    @AggregateIdentifier private String id;
    private OrderStatus status;

    protected OrderAggregate() {}

    @CommandHandler
    public OrderAggregate(Api.CreateOrder c) {
        if (c.customerId() == null || c.customerId().isBlank()) throw new IllegalArgumentException("customerId is required");
        if (c.lines() == null || c.lines().isEmpty()) throw new IllegalArgumentException("at least one order line is required");
        if (c.lines().stream().anyMatch(l -> l.quantity() <= 0 || l.unitPrice() < 0))
            throw new IllegalArgumentException("invalid order line (quantity > 0, price >= 0)");
        apply(new Api.OrderCreated(c.id(), c.customerId(), LocalDate.now().toString(), c.deliveryDate(), c.deliveryAddress(), c.lines()));
    }

    @CommandHandler
    public void handle(Api.ChangeStatus c) {
        if (!NEXT.getOrDefault(status, Set.of()).contains(c.status()))
            throw new IllegalStateException(status + " -> " + c.status() + " is not allowed");
        apply(new Api.OrderStatusChanged(c.id(), c.status()));
    }

    @EventSourcingHandler
    protected void on(Api.OrderCreated e) { this.id = e.id(); this.status = CREATED; }

    @EventSourcingHandler
    protected void on(Api.OrderStatusChanged e) { this.status = e.status(); }
}