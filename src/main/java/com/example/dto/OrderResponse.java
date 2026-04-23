package com.example.dto;

import java.time.Instant;
import java.util.List;

import com.example.OrderStatus;

public class OrderResponse {

    private Long id;
    private String customerEmail;
    private OrderStatus status;
    private Integer orderTotal;
    private Instant createdAt;
    private List<OrderItemResponse> items;

    public OrderResponse() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public Integer getorderTotal() {
        return orderTotal;
    }

    public void setorderTotal(Integer orderTotal) {
        this.orderTotal = orderTotal;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public List<OrderItemResponse> getItems() {
        return items;
    }

    public void setItems(List<OrderItemResponse> items) {
        this.items = items;
    }
}

