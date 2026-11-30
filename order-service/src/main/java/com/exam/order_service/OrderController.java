package com.exam.order_service;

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
public class OrderController {
    public record Body(String customerId, String deliveryAddress, String deliveryDate, List<Api.Line> lines) {}

    private final CommandGateway commands;
    private final QueryGateway queries;
    private final EventStore events;

    public OrderController(CommandGateway commands, QueryGateway queries, EventStore events) {
        this.commands = commands; this.queries = queries; this.events = events;
    }

    @PostMapping("/commands/orders")
    public CompletableFuture<String> create(@RequestBody Body b) {
        return commands.send(new Api.CreateOrder(UUID.randomUUID().toString(), b.customerId(), b.deliveryAddress(), b.deliveryDate(), b.lines()));
    }

    @PutMapping("/commands/orders/{id}/status/{status}")
    public CompletableFuture<Void> changeStatus(@PathVariable String id, @PathVariable Api.OrderStatus status) {
        return commands.send(new Api.ChangeStatus(id, status));
    }

    @GetMapping("/commands/orders/{id}/events")
    public List<Object> history(@PathVariable String id) {
        return events.readEvents(id).asStream().map(m -> (Object) m.getPayload()).toList();
    }

    @GetMapping("/queries/orders")
    public CompletableFuture<List<Order>> all(@RequestParam(defaultValue = "100") int limit) {
        return queries.query(new Api.GetAllOrders(limit), ResponseTypes.multipleInstancesOf(Order.class));
    }

    @GetMapping("/queries/orders/{id}")
    public CompletableFuture<Order> byId(@PathVariable String id) {
        return queries.query(new Api.GetOrder(id), ResponseTypes.instanceOf(Order.class));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> error(Exception e) { return ResponseEntity.badRequest().body(e.getMessage()); }
}