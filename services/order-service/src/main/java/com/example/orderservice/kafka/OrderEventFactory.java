package com.example.orderservice.kafka;

import java.util.HashMap;
import java.util.Map;
import com.example.orderservice.api.OrderItemRequest;
import com.example.orderservice.domain.Order;

public class OrderEventFactory {

    public static Map<String, Object> createOrderCreatedPayload(Order order) {
        Map<String, Object> payload = new HashMap<>();
        payload.put("orderId", order.getId());
        payload.put("customerId", order.getCustomer().getId());
        payload.put("amount", order.getOrderTotal());
        
        java.util.List<OrderItemRequest> itemRequests = order.getItems().stream().map(i -> {
            OrderItemRequest dto = new OrderItemRequest();
            dto.setProductId(i.getProductId());
            dto.setProductName(i.getProductName());
            dto.setQuantity(i.getQuantity());
            dto.setUnitPrice(i.getPrice());
            return dto;
        }).toList();
        
        payload.put("items", itemRequests);
        return payload;
    }
}
