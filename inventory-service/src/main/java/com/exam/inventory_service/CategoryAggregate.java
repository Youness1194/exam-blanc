package com.exam.inventory_service;

import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

@Aggregate
public class CategoryAggregate {
    @AggregateIdentifier private String id;
    protected CategoryAggregate() {}

    @CommandHandler
    public CategoryAggregate(Api.CreateCategory c) {
        if (c.name() == null || c.name().isBlank()) throw new IllegalArgumentException("name is required");
        AggregateLifecycle.apply(new Api.CategoryCreated(c.id(), c.name(), c.description()));
    }

    @EventSourcingHandler
    protected void on(Api.CategoryCreated e) { this.id = e.id(); }
}