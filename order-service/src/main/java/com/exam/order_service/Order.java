package com.exam.order_service;

import jakarta.persistence.*;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "orders")
public class Order {
    @Id public String id;
    public String customerId, orderDate, deliveryDate, deliveryAddress;
    @Enumerated(EnumType.STRING) public Api.OrderStatus status;
    public double total;
    @OneToMany(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "order_id")
    public List<OrderLine> lines = new ArrayList<>();
}