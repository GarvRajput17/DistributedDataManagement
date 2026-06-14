package com.example.orderservice.kafka.strategy;

import com.example.orderservice.domain.Order;
import org.springframework.stereotype.Component;

@Component("PAYMENT_FAILED")
public class PaymentFailedStrategy implements OrderEventStrategy {
    @Override
    public void handle(Order order) {
        order.markCancelled();
        order.markAsCancelled();
        order.markAsOrderCancelled();
    }
}
