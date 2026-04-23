package com.example.orderservice.domain;

public enum TrackOrderStatus {
    // applies only after the order has been paid
    ACCEPTED,    // order confirmed, not yet in fulfilment
    IN_PROGRESS, // order is being packed / processed
    SHIPPED,     // order handed to carrier
    DELIVERED,   // order received by customer
    CANCELLED,   // cancelled post-payment
    RETURNED     // customer returned; stock must be re-added to inventory
}
