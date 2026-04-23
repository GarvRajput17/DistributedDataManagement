package com.example.inventoryservice.domain;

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
@Table(name = "outbox_events")
public class InventoryOutboxEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "aggregate_type", nullable = false, length = 50)
    private String aggregateType;

    @Column(name = "aggregate_id", nullable = false)
    private Long aggregateId;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(name = "payload", nullable = false, length = 2000)
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InventoryOutboxEventStatus status = InventoryOutboxEventStatus.PENDING;

    @Column(name = "attempt_count", nullable = false)
    private Integer attemptCount = 0;

    @Column(name = "next_attempt_at", nullable = false)
    private Instant nextAttemptAt = Instant.now();

    @Column(name = "locked_by", length = 200)
    private String lockedBy;

    @Column(name = "locked_until")
    private Instant lockedUntil;

    @Column(name = "last_error", length = 1000)
    private String lastError;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    @Column(name = "published_at")
    private Instant publishedAt;

    protected InventoryOutboxEvent() {}

    public InventoryOutboxEvent(String aggregateType, Long aggregateId, String eventType, String payload) {
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.eventType = eventType;
        this.payload = payload;
    }

    public Long getAggregateId() {
        return aggregateId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public InventoryOutboxEventStatus getStatus() {
        return status;
    }

    public String getLockedBy() {
        return lockedBy;
    }

    public Instant getLockedUntil() {
        return lockedUntil;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public void markInProgress(String workerId, Instant leaseUntil) {
        this.status = InventoryOutboxEventStatus.IN_PROGRESS;
        this.lockedBy = workerId;
        this.lockedUntil = leaseUntil;
        this.attemptCount += 1;
        this.lastError = null;
        this.updatedAt = Instant.now();
    }

    public void markPublished() {
        this.status = InventoryOutboxEventStatus.PUBLISHED;
        this.publishedAt = Instant.now();
        this.lockedBy = null;
        this.lockedUntil = null;
        this.updatedAt = Instant.now();
    }

    public void markRetryableFailure(String errorMessage) {
        this.status = InventoryOutboxEventStatus.PENDING;
        this.lastError = errorMessage;
        this.lockedBy = null;
        this.lockedUntil = null;
        long delaySeconds = Math.min(300L, 1L << Math.min(attemptCount, 8));
        this.nextAttemptAt = Instant.now().plusSeconds(delaySeconds);
        this.updatedAt = Instant.now();
    }

    public boolean isClaimable(Instant now) {
        if (status == InventoryOutboxEventStatus.PUBLISHED) {
            return false;
        }
        if (status == InventoryOutboxEventStatus.IN_PROGRESS && lockedUntil != null && lockedUntil.isAfter(now)) {
            return false;
        }
        return nextAttemptAt == null || !nextAttemptAt.isAfter(now);
    }
}

