package com.exam.customer_service;

import org.axonframework.commandhandling.CommandHandler;
import org.axonframework.eventsourcing.EventSourcingHandler;
import org.axonframework.modelling.command.AggregateIdentifier;
import org.axonframework.modelling.command.AggregateLifecycle;
import org.axonframework.spring.stereotype.Aggregate;

@Aggregate
public class CustomerAggregate {
    @AggregateIdentifier private String id;

    protected CustomerAggregate() {}

    @CommandHandler
    public CustomerAggregate(Api.CreateCustomer c) {
        if (c.name() == null || c.name().isBlank()) throw new IllegalArgumentException("name is required");
        if (c.email() == null || !c.email().contains("@")) throw new IllegalArgumentException("valid email is required");
        AggregateLifecycle.apply(new Api.CustomerCreated(c.id(), c.name(), c.address(), c.email(), c.phone()));
    }

    @CommandHandler
    public void handle(Api.UpdateCustomer c) {
        AggregateLifecycle.apply(new Api.CustomerUpdated(c.id(), c.name(), c.address(), c.email(), c.phone()));
    }

    @EventSourcingHandler
    protected void on(Api.CustomerCreated e) { this.id = e.id(); }
}