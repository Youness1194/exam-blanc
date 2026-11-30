package com.exam.customer_service;

import org.axonframework.modelling.command.TargetAggregateIdentifier;

public final class Api {
    public record CreateCustomer(@TargetAggregateIdentifier String id, String name, String address, String email, String phone) {}
    public record UpdateCustomer(@TargetAggregateIdentifier String id, String name, String address, String email, String phone) {}
    public record CustomerCreated(String id, String name, String address, String email, String phone) {}
    public record CustomerUpdated(String id, String name, String address, String email, String phone) {}
    public record GetAllCustomers(int limit) {}
    public record GetCustomer(String id) {}
}