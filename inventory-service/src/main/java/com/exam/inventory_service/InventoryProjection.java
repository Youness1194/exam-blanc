package com.exam.inventory_service;

import java.util.List;
import java.util.NoSuchElementException;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

@Component
@ProcessingGroup("inventory-projection")
public class InventoryProjection {
    private final CategoryRepository categories;
    private final ProductRepository products;

    public InventoryProjection(CategoryRepository categories, ProductRepository products) {
        this.categories = categories; this.products = products;
    }

    @EventHandler
    public void on(Api.CategoryCreated e) { categories.save(new Category(e.id(), e.name(), e.description())); }

    @EventHandler
    public void on(Api.ProductCreated e) { products.save(new Product(e.id(), e.name(), e.price(), e.quantity(), e.state(), e.categoryId())); }

    @EventHandler
    public void on(Api.ProductUpdated e) { products.save(new Product(e.id(), e.name(), e.price(), e.quantity(), e.state(), e.categoryId())); }

    @QueryHandler
    public List<Category> on(Api.GetAllCategories q) { return categories.findAll().stream().limit(q.limit()).toList(); }

    @QueryHandler
    public List<Product> on(Api.GetAllProducts q) { return products.findAll().stream().limit(q.limit()).toList(); }

    @QueryHandler
    public Product on(Api.GetProduct q) {
        return products.findById(q.id()).orElseThrow(() -> new NoSuchElementException("product not found: " + q.id()));
    }
}