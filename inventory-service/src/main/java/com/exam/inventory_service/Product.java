package com.exam.inventory_service;

import jakarta.persistence.*;

@Entity
public class Product {
    @Id public String id;
    public String name;
    public double price;
    public int quantity;
    @Enumerated(EnumType.STRING) public Api.ProductState state;
    public String categoryId;
    public Product() {}
    public Product(String id, String name, double price, int quantity, Api.ProductState state, String categoryId) {
        this.id = id; this.name = name; this.price = price; this.quantity = quantity; this.state = state; this.categoryId = categoryId;
    }
}