package com.example.orderservice.kafka.strategy;

import com.example.orderservice.domain.Order;
import org.springframework.stereotype.Component;

@Component("SHIPMENT_CREATED")
public class ShipmentCreatedStrategy implements OrderEventStrategy {
    @Override
    public void handle(Order order) {
        order.markAsAccepted();
    }
}
