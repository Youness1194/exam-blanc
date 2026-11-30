package com.exam.customer_service;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Customer {
    @Id public String id;
    public String name, address, email, phone;
    public Customer() {}
    public Customer(String id, String name, String address, String email, String phone) {
        this.id = id; this.name = name; this.address = address; this.email = email; this.phone = phone;
    }
}