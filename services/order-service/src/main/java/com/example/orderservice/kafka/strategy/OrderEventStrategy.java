package com.example.orderservice.kafka.strategy;

import com.example.orderservice.domain.Order;

public interface OrderEventStrategy {
    void handle(Order order);
}
