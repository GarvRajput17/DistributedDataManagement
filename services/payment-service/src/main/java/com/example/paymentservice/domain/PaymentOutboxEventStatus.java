package com.example.paymentservice.domain;

public enum PaymentOutboxEventStatus {
    PENDING,
    IN_PROGRESS,
    FAILED,
    PUBLISHED
}

