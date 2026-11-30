package com.exam.inventory_service;

import static com.exam.inventory_service.Api.ProductState.*;
import static org.axonframework.modelling.command.AggregateLifecycle.apply;

import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.spring.stereotype.Aggregate;

@Aggregate
public class ProductAggregate {
    @AggregateIdentifier private String id;
    protected ProductAggregate() {}

    @CommandHandler
    public ProductAggregate(Api.CreateProduct c) {
        check(c.name(), c.price(), c.quantity());
        apply(new Api.ProductCreated(c.id(), c.name(), c.price(), c.quantity(), state(c.state(), c.quantity()), c.categoryId()));
    }

    @CommandHandler
    public void handle(Api.UpdateProduct c) {
        check(c.name(), c.price(), c.quantity());
        apply(new Api.ProductUpdated(c.id(), c.name(), c.price(), c.quantity(), state(c.state(), c.quantity()), c.categoryId()));
    }

    @EventSourcingHandler
    protected void on(Api.ProductCreated e) { this.id = e.id(); }

    private static void check(String name, double price, int qty) {
        if (name == null || name.isBlank()) throw new IllegalArgumentException("name is required");
        if (price < 0 || qty < 0) throw new IllegalArgumentException("price and quantity must be >= 0");
    }

    private static Api.ProductState state(Api.ProductState s, int qty) {
        if (s == null || s == AVAILABLE || s == OUT_OF_STOCK) return qty > 0 ? AVAILABLE : OUT_OF_STOCK;
        return s;
    }
}