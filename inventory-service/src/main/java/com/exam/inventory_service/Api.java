package com.exam.inventory_service;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public final class Api {
    public enum ProductState { AVAILABLE, OUT_OF_STOCK, IN_PRODUCTION, DISCONTINUED }

    public record CreateCategory(@TargetAggregateIdentifier String id, String name, String description) {}
    public record CategoryCreated(String id, String name, String description) {}

    public record CreateProduct(@TargetAggregateIdentifier String id, String name, double price, int quantity, ProductState state, String categoryId) {}
    public record UpdateProduct(@TargetAggregateIdentifier String id, String name, double price, int quantity, ProductState state, String categoryId) {}
    public record ProductCreated(String id, String name, double price, int quantity, ProductState state, String categoryId) {}
    public record ProductUpdated(String id, String name, double price, int quantity, ProductState state, String categoryId) {}

    public record GetAllCategories(int limit) {}
    public record GetAllProducts(int limit) {}
    public record GetProduct(String id) {}
}