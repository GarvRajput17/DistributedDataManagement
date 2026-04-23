package com.example.shipmentservice.domain;

// Tracks the delivery lifecycle — only relevant after an order is paid.
// Mirrors TrackOrderStatus in order-service; each service owns its own copy of the enum.
public enum ShipmentStatus {
    ACCEPTED,    // shipment record created, not yet dispatched
    IN_PROGRESS, // being packed / processed at warehouse
    SHIPPED,     // handed to carrier (like DHL / our own delivery fleet)
    DELIVERED,   // received by customer
    CANCELLED,   // cancelled post-payment (e.g. item out of stock after payment)
    RETURNED     // customer returned the order — inventory must be restocked
}
