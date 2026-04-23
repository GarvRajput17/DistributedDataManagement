package com.example.orderservice.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.orderservice.api.OrderItemRequest;
import com.example.orderservice.api.OrderResponse;
import com.example.orderservice.api.PlaceOrderRequest;
import com.example.orderservice.client.InventoryClient;
import com.example.orderservice.client.PaymentClient;
import com.example.orderservice.client.ShipmentClient;
import com.example.orderservice.domain.Customer;
import com.example.orderservice.domain.Order;
import com.example.orderservice.domain.OrderItem;
import com.example.orderservice.repo.CustomerDatabase;
import com.example.orderservice.repo.OrderDatabase;

@Service
public class OrderApplicationService {

    private final CustomerDatabase customerDatabase;
    private final OrderDatabase orderDatabase;
    private final InventoryClient inventoryClient;
    private final PaymentClient paymentClient;
    private final ShipmentClient shipmentClient;
    private final CompensationService compensationService;
    private final OutboxService outboxService;

    public OrderApplicationService(CustomerDatabase customerDatabase,OrderDatabase orderDatabase,InventoryClient inventoryClient,PaymentClient paymentClient,ShipmentClient shipmentClient, CompensationService compensationService,OutboxService outboxService) {
        this.customerDatabase = customerDatabase;
        this.orderDatabase = orderDatabase;
        this.inventoryClient = inventoryClient;
        this.paymentClient = paymentClient;
        this.shipmentClient = shipmentClient;
        this.compensationService = compensationService;
        this.outboxService = outboxService;
    }

    @Transactional
    public OrderResponse placeOrder(PlaceOrderRequest request) {
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new IllegalArgumentException("Order must contain at least one item");
        }

        Customer customer = customerDatabase.findByEmail(request.getCustomerEmail())
                .orElseThrow(() -> new IllegalArgumentException("Customer not found: " + request.getCustomerEmail()));

        Order order = new Order(customer);
        order = orderDatabase.save(order);
        outboxService.enqueueOrderEvent(order.getId(), "ORDER_CREATED", "order created");

        // check if there exists stock for each item in the order that we required
        List<OrderItemRequest> reservedItems = new ArrayList<>();
        for (OrderItemRequest item : request.getItems()) {
            boolean reserved = inventoryClient.reserve(order.getId(), item.getProductId(), item.getQuantity());
            if (!reserved) {
                //release already-reserved items before giving up for accurate count that we get
                // this works as a compensation in case some order items are not available in the inventory
                for (OrderItemRequest r : reservedItems) {
                    inventoryClient.release(order.getId(), r.getProductId(), r.getQuantity());
                }
                order.markCancelled();
                order.markAsCancelled();
                order.markAsOrderCancelled();
                orderDatabase.save(order);
                outboxService.enqueueOrderEvent(order.getId(), "ORDER_CANCELLED", "inventory reservation failed");
                throw new IllegalStateException("Could not reserve stock for product "
                        + item.getProductId() + " — rolled back " + reservedItems.size() + " prior reservation(s)");
            }
            reservedItems.add(item);
            order.addItem(new OrderItem(item.getProductId(), item.getProductName(), item.getQuantity(), item.getUnitPrice()));
        }
        // all line items reserved, save this step for the logger tracking
        order.markStockReserved();
        order = orderDatabase.save(order);
        outboxService.enqueueOrderEvent(order.getId(), "STOCK_RESERVED", "all stock reserved");
        // signal payment is about to be attempted, this will be useful for crash recovery
        order.markPaymentPending();
        order = orderDatabase.save(order);
        outboxService.enqueueOrderEvent(order.getId(), "PAYMENT_PENDING", "attempting payment");
        boolean charged = paymentClient.charge(order.getId(), order.getOrderTotal());
        if (!charged) {
            // compensation: release every reserved item then cancel
            for (OrderItem item : order.getItems()) {
                inventoryClient.release(order.getId(), item.getProductId(), item.getQuantity());
            }
            order.markCancelled();
            order.markAsCancelled();
            order.markAsOrderCancelled();
            order = orderDatabase.save(order);
            outboxService.enqueueOrderEvent(order.getId(), "ORDER_CANCELLED", "payment failed");
            throw new IllegalStateException("Payment failed — all stock reservations released, order cancelled");
        }

        order.markPaid();
        order.markAsPaid();
        order = orderDatabase.save(order);
        outboxService.enqueueOrderEvent(order.getId(), "ORDER_PAID", "payment succeeded");
        
     //if shipment creation fails, refund the payment and release all stock
        boolean shipmentCreated = shipmentClient.createShipment(order.getId());
        if (!shipmentCreated) {
            // Persist compensation tasks so failures do not leave this order unrecoverable.
            compensationService.enqueueShipmentFailureCompensations(order);
            // Best-effort immediate attempt; remaining tasks are retried asynchronously.
            compensationService.processPendingForOrder(order.getId());
            order.markCancelled();
            order.markAsCancelled();
            order.markAsOrderCancelled();
            order = orderDatabase.save(order);
            outboxService.enqueueOrderEvent(order.getId(), "ORDER_CANCELLED", "shipment creation failed");
            throw new IllegalStateException(
                    "Shipment creation failed — compensation queued and retry worker will continue until complete");
        }
        outboxService.enqueueOrderEvent(order.getId(), "SHIPMENT_CREATED", "shipment created");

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

