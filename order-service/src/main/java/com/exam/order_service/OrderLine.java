package com.exam.order_service;

import jakarta.persistence.*;

@Entity
public class OrderLine {
    @Id @GeneratedValue(strategy = GenerationType.UUID) public String id;
    public String productId;
    public int quantity;
    public double unitPrice, discount;
    public OrderLine() {}
    public OrderLine(String productId, int quantity, double unitPrice, double discount) {
        this.productId = productId; this.quantity = quantity; this.unitPrice = unitPrice; this.discount = discount;
    }
}