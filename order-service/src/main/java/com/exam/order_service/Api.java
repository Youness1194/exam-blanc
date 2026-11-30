package com.exam.order_service;

import java.util.List;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public final class Api {
    public enum OrderStatus { CREATED, ACTIVATED, ABANDONED, IN_PREPARATION, SHIPPED, DELIVERED }

    public record Line(String productId, int quantity, double unitPrice, double discount) {}

    public record CreateOrder(@TargetAggregateIdentifier String id, String customerId, String deliveryAddress, String deliveryDate, List<Line> lines) {}
    public record ChangeStatus(@TargetAggregateIdentifier String id, OrderStatus status) {}

    public record OrderCreated(String id, String customerId, String orderDate, String deliveryDate, String deliveryAddress, List<Line> lines) {}
    public record OrderStatusChanged(String id, OrderStatus status) {}

    public record GetAllOrders(int limit) {}
    public record GetOrder(String id) {}

    public static double total(List<Line> lines) {
        return lines.stream().mapToDouble(l -> l.quantity() * l.unitPrice() * (1 - l.discount() / 100)).sum();
    }
}