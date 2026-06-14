package com.example.orderservice.kafka.strategy;

import com.example.orderservice.domain.Order;
import org.springframework.stereotype.Component;

@Component("PAYMENT_CHARGED")
public class PaymentChargedStrategy implements OrderEventStrategy {
    @Override
    public void handle(Order order) {
        order.markPaid();
        order.markAsPaid();
    }
}
