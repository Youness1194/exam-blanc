package com.exam.customer_service;

import java.util.List;
import java.util.NoSuchElementException;
import org.axonframework.config.ProcessingGroup;
import org.axonframework.eventhandling.EventHandler;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;

@Component
@ProcessingGroup("customer-projection")
public class CustomerProjection {
    private final CustomerRepository repo;
    public CustomerProjection(CustomerRepository repo) { this.repo = repo; }

    @EventHandler
    public void on(Api.CustomerCreated e) { repo.save(new Customer(e.id(), e.name(), e.address(), e.email(), e.phone())); }

    @EventHandler
    public void on(Api.CustomerUpdated e) { repo.save(new Customer(e.id(), e.name(), e.address(), e.email(), e.phone())); }

    @QueryHandler
    public List<Customer> on(Api.GetAllCustomers q) { return repo.findAll().stream().limit(q.limit()).toList(); }

    @QueryHandler
    public Customer on(Api.GetCustomer q) {
        return repo.findById(q.id()).orElseThrow(() -> new NoSuchElementException("customer not found: " + q.id()));
    }
}