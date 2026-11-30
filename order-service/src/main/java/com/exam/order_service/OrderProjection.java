package com.exam.order_service;

import java.util.List;
import java.util.NoSuchElementException;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

@Component
@ProcessingGroup("order-projection")
public class OrderProjection {
    private final OrderRepository repo;
    public OrderProjection(OrderRepository repo) { this.repo = repo; }

    @EventHandler
    public void on(Api.OrderCreated e) {
        Order o = new Order();
        o.id = e.id(); o.customerId = e.customerId(); o.orderDate = e.orderDate();
        o.deliveryDate = e.deliveryDate(); o.deliveryAddress = e.deliveryAddress();
        o.status = Api.OrderStatus.CREATED; o.total = Api.total(e.lines());
        e.lines().forEach(l -> o.lines.add(new OrderLine(l.productId(), l.quantity(), l.unitPrice(), l.discount())));
        repo.save(o);
    }

    @EventHandler
    public void on(Api.OrderStatusChanged e) {
        repo.findById(e.id()).ifPresent(o -> { o.status = e.status(); repo.save(o); });
    }

    @QueryHandler
    public List<Order> on(Api.GetAllOrders q) { return repo.findAll().stream().limit(q.limit()).toList(); }

    @QueryHandler
    public Order on(Api.GetOrder q) {
        return repo.findById(q.id()).orElseThrow(() -> new NoSuchElementException("order not found: " + q.id()));
    }
}