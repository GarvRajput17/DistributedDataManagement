package com.example.orderservice.kafka.strategy;

import com.example.orderservice.domain.Order;
import org.springframework.stereotype.Component;

@Component("STOCK_RESERVATION_FAILED")
public class StockFailedStrategy implements OrderEventStrategy {
    @Override
    public void handle(Order order) {
        order.markCancelled();
        order.markAsCancelled();
        order.markAsOrderCancelled();
    }
}
