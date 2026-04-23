package com.example.orderservice.domain;

public enum ProcessStatus {
    PENDING,         // order row exists, but processing has not started yet
    STOCK_RESERVED,  // stock has been reserved for all line items
    PAYMENT_PENDING, // reservation done; waiting for payment (used for retry/recovery)
    PAID,            // payment successful
    CANCELLED        // order cancelled (by user or system compensation)
}
