package com.example.orderservice.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "compensation_tasks")
public class CompensationTask {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Enumerated(EnumType.STRING)
    @Column(name = "task_type", nullable = false)
    private CompensationTaskType taskType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private CompensationTaskStatus status = CompensationTaskStatus.PENDING;

    @Column(name = "product_id")
    private Long productId;

    @Column
    private Integer quantity;

    @Column(name = "attempt_count", nullable = false)
    private Integer attemptCount = 0;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt = Instant.now();

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected CompensationTask() {}

    public static CompensationTask refundPayment(Long orderId) {
        CompensationTask task = new CompensationTask();
        task.orderId = orderId;
        task.taskType = CompensationTaskType.REFUND_PAYMENT;
        return task;
    }

    public static CompensationTask releaseStock(Long orderId, Long productId, Integer quantity) {
        CompensationTask task = new CompensationTask();
        task.orderId = orderId;
        task.taskType = CompensationTaskType.RELEASE_STOCK;
        task.productId = productId;
        task.quantity = quantity;
        return task;
    }

    public Long getId() {
        return id;
    }

    public Long getOrderId() {
        return orderId;
    }

    public CompensationTaskType getTaskType() {
        return taskType;
    }

    public CompensationTaskStatus getStatus() {
        return status;
    }

    public Long getProductId() {
        return productId;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public Integer getAttemptCount() {
        return attemptCount;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public String getLastError() {
        return lastError;
    }

    public void markCompleted() {
        this.status = CompensationTaskStatus.COMPLETED;
        this.lastError = null;
        this.updatedAt = Instant.now();
    }

    public void markRetryableFailure(Exception error) {
        this.attemptCount += 1;
        this.lastError = error.getMessage();
        // Exponential backoff capped at 5 minutes.
        long delaySeconds = Math.min(300L, 1L << Math.min(attemptCount, 8));
        this.nextAttemptAt = Instant.now().plusSeconds(delaySeconds);
        this.updatedAt = Instant.now();
    }
}

