package com.example.shipmentservice.api;

// Sent by order-service right after an order is successfully paid.
public class CreateShipmentRequest {

    private Long orderId;

    public CreateShipmentRequest() {}

    public CreateShipmentRequest(Long orderId) {
        this.orderId = orderId;
    }

    public Long getOrderId() { return orderId; }
    public void setOrderId(Long orderId) { this.orderId = orderId; }
}
