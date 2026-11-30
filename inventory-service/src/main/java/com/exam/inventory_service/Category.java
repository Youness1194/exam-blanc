package com.exam.inventory_service;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;

@Entity
public class Category {
    @Id public String id;
    public String name, description;
    public Category() {}
    public Category(String id, String name, String description) { this.id = id; this.name = name; this.description = description; }
}