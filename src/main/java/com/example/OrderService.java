package com.example;

import java.time.Instant;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.dto.OrderItemRequest;
import com.example.dto.OrderItemResponse;
import com.example.dto.OrderResponse;
import com.example.dto.PlaceOrderRequest;

@Service
public class OrderService {

    private final CustomerDatabase customerDatabase;
    private final ProductDatabase productDatabase;
    private final stockInventory stockInventory;
    private final OrderDatabase orderDatabase;
    private final PaymentTransactionDatabase paymentTransactionDatabase;

    public OrderService(CustomerDatabase customerDatabase,
                        ProductDatabase productDatabase,
                        stockInventory stockInventory,
                        OrderDatabase orderDatabase,
                        PaymentTransactionDatabase paymentTransactionDatabase) {
        this.customerDatabase = customerDatabase;
        this.productDatabase = productDatabase;
        this.stockInventory = stockInventory;
        this.orderDatabase = orderDatabase;
        this.paymentTransactionDatabase = paymentTransactionDatabase;
    }

    @Transactional
    public OrderResponse placeOrder(PlaceOrderRequest request) {
        Customer customer = customerDatabase.findByEmail(request.getCustomerEmail())
                .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + request.getCustomerEmail()));

        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one item");
        }

        int total = 0;
        Order order = new Order(customer, OrderStatus.PLACED, 0);

        for (OrderItemRequest itemReq : request.getItems()) {
            Product product = productDatabase.findById(itemReq.getProductId())
                    .orElseThrow(() -> new IllegalArgumentException("Product not found: " + itemReq.getProductId()));

            InventoryStock stock = stockInventory.findByProductId(product.getId())
                    .orElseThrow(() -> new IllegalStateException("No stock record for product: " + product.getId()));

            if (stock.getAvailableQty() < itemReq.getQuantity()) {
                throw new IllegalStateException("Insufficient stock for product: " + product.getId());
            }

            int lineTotal = product.getPrice() * itemReq.getQuantity();
            total += lineTotal;

            // reduce stock
            stock.setAvailableQty(stock.getAvailableQty() - itemReq.getQuantity());
            stock.setUpdatedAt(Instant.now());
            stockInventory.save(stock);

            OrderItem orderItem = new OrderItem(product, itemReq.getQuantity(), product.getPrice());
            order.addItem(orderItem);
        }

        order = orderDatabase.save(order);
        order.setStatus(OrderStatus.PAID);
        order = orderDatabase.save(order);

        PaymentTransaction tx = new PaymentTransaction(order, total, PaymentStatus.SUCCESS, "FAKE-PAYMENT");
        paymentTransactionDatabase.save(tx);

        return mapToResponse(order);
    }

    @Transactional(readOnly = true)
    public OrderResponse getOrder(Long id) {
        Order order = orderDatabase.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Order not found: " + id));
        return mapToResponse(order);
    }

    private OrderResponse mapToResponse(Order order) {
        OrderResponse resp = new OrderResponse();
        resp.setId(order.getId());
        resp.setCustomerEmail(order.getCustomer().getEmail());
        resp.setStatus(order.getStatus());
        resp.setorderTotal(order.getorderTotal());
        resp.setCreatedAt(order.getCreatedAt());

        List<OrderItemResponse> itemResponses = order.getItems().stream().map(oi -> {
            OrderItemResponse r = new OrderItemResponse();
            r.setProductId(oi.getProduct().getId());
            r.setProductName(oi.getProduct().getName());
            r.setQuantity(oi.getQuantity());
            r.setUnitPrice(oi.getPrice());
            return r;
        }).collect(Collectors.toList());

        resp.setItems(itemResponses);
        return resp;
    }
}

