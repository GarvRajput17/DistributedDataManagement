package com.example.orderservice.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.orderservice.api.OrderItemRequest;
import com.example.orderservice.api.OrderResponse;
import com.example.orderservice.api.PlaceOrderRequest;
import com.example.orderservice.domain.Customer;
import com.example.orderservice.domain.Order;
import com.example.orderservice.domain.OrderItem;
import com.example.orderservice.repo.CustomerDatabase;
import com.example.orderservice.repo.OrderDatabase;

@Service
public class OrderApplicationService {

    private final CustomerDatabase customerDatabase;
    private final OrderDatabase orderDatabase;
    private final OutboxService outboxService;
    private final com.fasterxml.jackson.databind.ObjectMapper objectMapper;

    public OrderApplicationService(CustomerDatabase customerDatabase, 
                                   OrderDatabase orderDatabase, 
                                   OutboxService outboxService,
                                   com.fasterxml.jackson.databind.ObjectMapper objectMapper) {
        this.customerDatabase = customerDatabase;
        this.orderDatabase = orderDatabase;
        this.outboxService = outboxService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public OrderResponse placeOrder(PlaceOrderRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one item");
        }

        Customer customer = customerDatabase.findByEmail(request.getCustomerEmail())
                .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + request.getCustomerEmail()));

        Order.Builder orderBuilder = new Order.Builder(customer);
        for (OrderItemRequest item : request.getItems()) {
            orderBuilder.addItem(item.getProductId(), item.getProductName(), item.getQuantity(), item.getUnitPrice());
        }
        Order order = orderDatabase.save(orderBuilder.build());

        try {
            Map<String, Object> payload = com.example.orderservice.kafka.OrderEventFactory.createOrderCreatedPayload(order);
            String fullPayload = objectMapper.writeValueAsString(payload);
            outboxService.enqueueOrderEvent(order.getId(), "ORDER_CREATED", fullPayload);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize order payload", e);
        }

        return toResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long orderId) {
        Order order = orderDatabase.findById(orderId)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderId));
        return toResponse(order);
    }

    private OrderResponse toResponse(Order order) {
        OrderResponse response = new OrderResponse();
        response.setOrderId(order.getId());
        response.setStatus(order.getStatus());
        response.setProcessStatus(order.getProcessStatus());
        response.setTrackOrderStatus(order.getTrackOrderStatus());
        response.setOrderTotal(order.getOrderTotal());
        List<OrderItemRequest> items = order.getItems().stream().map(i -> {
            OrderItemRequest dto = new OrderItemRequest();
            dto.setProductId(i.getProductId());
            dto.setProductName(i.getProductName());
            dto.setQuantity(i.getQuantity());
            dto.setUnitPrice(i.getPrice());
            return dto;
        }).toList();
        response.setItems(items);
        return response;
    }
}

