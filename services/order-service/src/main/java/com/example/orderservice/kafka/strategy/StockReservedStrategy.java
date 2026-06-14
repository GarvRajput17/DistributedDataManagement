package com.example.orderservice.kafka.strategy;

import com.example.orderservice.domain.Order;
import org.springframework.stereotype.Component;

@Component("STOCK_RESERVED")
public class StockReservedStrategy implements OrderEventStrategy {
    @Override
    public void handle(Order order) {
        order.markStockReserved();
        order.markPaymentPending();
    }
}
