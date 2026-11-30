package com.exam.inventory_service;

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
public class InventoryController {
    public record CategoryBody(String name, String description) {}
    public record ProductBody(String name, double price, int quantity, Api.ProductState state, String categoryId) {}

    private final CommandGateway commands;
    private final QueryGateway queries;
    private final EventStore events;

    public InventoryController(CommandGateway commands, QueryGateway queries, EventStore events) {
        this.commands = commands; this.queries = queries; this.events = events;
    }

    @PostMapping("/commands/categories")
    public CompletableFuture<String> createCategory(@RequestBody CategoryBody b) {
        return commands.send(new Api.CreateCategory(UUID.randomUUID().toString(), b.name(), b.description()));
    }

    @PostMapping("/commands/products")
    public CompletableFuture<String> createProduct(@RequestBody ProductBody b) {
        return commands.send(new Api.CreateProduct(UUID.randomUUID().toString(), b.name(), b.price(), b.quantity(), b.state(), b.categoryId()));
    }

    @PutMapping("/commands/products/{id}")
    public CompletableFuture<Void> updateProduct(@PathVariable String id, @RequestBody ProductBody b) {
        return commands.send(new Api.UpdateProduct(id, b.name(), b.price(), b.quantity(), b.state(), b.categoryId()));
    }

    @GetMapping("/commands/products/{id}/events")
    public List<Object> history(@PathVariable String id) {
        return events.readEvents(id).asStream().map(m -> (Object) m.getPayload()).toList();
    }

    @GetMapping("/queries/categories")
    public CompletableFuture<List<Category>> categories(@RequestParam(defaultValue = "100") int limit) {
        return queries.query(new Api.GetAllCategories(limit), ResponseTypes.multipleInstancesOf(Category.class));
    }

    @GetMapping("/queries/products")
    public CompletableFuture<List<Product>> products(@RequestParam(defaultValue = "100") int limit) {
        return queries.query(new Api.GetAllProducts(limit), ResponseTypes.multipleInstancesOf(Product.class));
    }

    @GetMapping("/queries/products/{id}")
    public CompletableFuture<Product> product(@PathVariable String id) {
        return queries.query(new Api.GetProduct(id), ResponseTypes.instanceOf(Product.class));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> error(Exception e) { return ResponseEntity.badRequest().body(e.getMessage()); }
}