package com.example.orderservice.domain;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Version;


// for each order, we need to have customer_id, status, order_total, created_at, and items.

@Entity
@Table(name = "orders")
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // order will have many to one relationship with customer
    // fetch type is lazy, because we don't need to fetch the customer every time we fetch an order 
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderStatus status;

    @Column(name = "order_total", nullable = false, precision = 19, scale = 2)
    private BigDecimal orderTotal;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Enumerated(EnumType.STRING)
    @Column(name = "process_status", nullable = false)
    private ProcessStatus processStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "track_order_status", nullable = false)
    private TrackOrderStatus trackOrderStatus;
// order will have one to many relationship with order items
// cascade type is all, because we want to delete all the order items when we delete an order
// orphan removal is true, because we want to delete the order items when we delete an order
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    @Version
    private Long version;

    protected Order() {}

    private Order(Builder builder) {
        this.customer = builder.customer;
        this.status = OrderStatus.PLACED;
        this.orderTotal = BigDecimal.ZERO;
        this.processStatus = ProcessStatus.PENDING;
        this.trackOrderStatus = TrackOrderStatus.ACCEPTED;
        if (builder.items != null) {
            builder.items.forEach(this::addItem);
        }
    }

    public static class Builder {
        private final Customer customer;
        private List<OrderItem> items = new java.util.ArrayList<>();

        public Builder(Customer customer) {
            this.customer = customer;
        }

        public Builder addItem(Long productId, String productName, Integer quantity, BigDecimal price) {
            this.items.add(new OrderItem(productId, productName, quantity, price));
            return this;
        }

        public Order build() {
            return new Order(this);
        }
    }

    public static Order createNew(Customer customer) {
        return new Builder(customer).build();
    }

    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
        orderTotal = orderTotal.add(item.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
    }

    public Long getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public BigDecimal getOrderTotal() {
        return orderTotal;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public List<OrderItem> getItems() {
        return items;
    }

    public void markPaid() {
        if (this.status == OrderStatus.CANCELLED) {
            throw new IllegalStateException("Cannot mark a cancelled order as paid");
        }
        this.status = OrderStatus.PAID;
    }

    public void markCancelled() {
        this.status = OrderStatus.CANCELLED;
    }

    // process status methods
    public void markStockReserved() {
        if (this.processStatus != ProcessStatus.PENDING) {
            throw new IllegalStateException("Invalid transition to STOCK_RESERVED from " + this.processStatus);
        }
        this.processStatus = ProcessStatus.STOCK_RESERVED;
    }

    public void markPaymentPending() {
        if (this.processStatus != ProcessStatus.STOCK_RESERVED) {
            throw new IllegalStateException("Invalid transition to PAYMENT_PENDING from " + this.processStatus);
        }
        this.processStatus = ProcessStatus.PAYMENT_PENDING;
    }

    public void markAsPaid() {
        if (this.processStatus != ProcessStatus.PAYMENT_PENDING) {
            throw new IllegalStateException("Invalid transition to PAID from " + this.processStatus);
        }
        this.processStatus = ProcessStatus.PAID;
    }

    public void markAsCancelled() {
        if (this.processStatus == ProcessStatus.CANCELLED) {
            return;
        }
        this.processStatus = ProcessStatus.CANCELLED;
    }

    public ProcessStatus getProcessStatus() {
        return processStatus;
    }

    public TrackOrderStatus getTrackOrderStatus() {
        return trackOrderStatus;
    }

    public void setTrackOrderStatus(TrackOrderStatus trackOrderStatus) {
        this.trackOrderStatus = trackOrderStatus;
    }
    public void markAsAccepted() {
        this.trackOrderStatus = TrackOrderStatus.ACCEPTED;
    }
    public void markAsInProgress() {
        this.trackOrderStatus = TrackOrderStatus.IN_PROGRESS;
    }
    public void markAsShipped() {
        this.trackOrderStatus = TrackOrderStatus.SHIPPED;
    }
    public void markAsDelivered() {
        this.trackOrderStatus = TrackOrderStatus.DELIVERED;
    }
    public void markAsOrderCancelled() {
        this.trackOrderStatus = TrackOrderStatus.CANCELLED;
    }
    public void markAsReturned() {
        this.trackOrderStatus = TrackOrderStatus.RETURNED;
    }

}

