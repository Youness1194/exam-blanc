package com.exam.customer_service;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class CustomerController {
    public record Body(String name, String address, String email, String phone) {}

    private final CommandGateway commands;
    private final QueryGateway queries;
    private final EventStore events;

    public CustomerController(CommandGateway commands, QueryGateway queries, EventStore events) {
        this.commands = commands; this.queries = queries; this.events = events;
    }

    @PostMapping("/commands/customers")
    public CompletableFuture<String> create(@RequestBody Body b) {
        return commands.send(new Api.CreateCustomer(UUID.randomUUID().toString(), b.name(), b.address(), b.email(), b.phone()));
    }

    @PutMapping("/commands/customers/{id}")
    public CompletableFuture<Void> update(@PathVariable String id, @RequestBody Body b) {
        return commands.send(new Api.UpdateCustomer(id, b.name(), b.address(), b.email(), b.phone()));
    }

    @GetMapping("/commands/customers/{id}/events")
    public List<Object> history(@PathVariable String id) {
        return events.readEvents(id).asStream().map(m -> (Object) m.getPayload()).toList();
    }

    @GetMapping("/queries/customers")
    public CompletableFuture<List<Customer>> all(@RequestParam(defaultValue = "100") int limit) {
        return queries.query(new Api.GetAllCustomers(limit), ResponseTypes.multipleInstancesOf(Customer.class));
    }

    @GetMapping("/queries/customers/{id}")
    public CompletableFuture<Customer> byId(@PathVariable String id) {
        return queries.query(new Api.GetCustomer(id), ResponseTypes.instanceOf(Customer.class));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> error(Exception e) { return ResponseEntity.badRequest().body(e.getMessage()); }
}