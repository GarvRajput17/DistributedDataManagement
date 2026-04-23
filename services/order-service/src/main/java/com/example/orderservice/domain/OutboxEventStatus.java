package com.example.orderservice.domain;

public enum OutboxEventStatus {
    PENDING,
    IN_PROGRESS,
    FAILED,
    PUBLISHED
}

