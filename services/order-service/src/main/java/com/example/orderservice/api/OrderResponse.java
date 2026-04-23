package com.example.orderservice.api;

import java.math.BigDecimal;
import java.util.List;

import com.example.orderservice.domain.OrderStatus;
import com.example.orderservice.domain.ProcessStatus;
import com.example.orderservice.domain.TrackOrderStatus;

public class OrderResponse {
    private Long orderId;
    private OrderStatus status;
    private ProcessStatus processStatus;
    private TrackOrderStatus trackOrderStatus;
    private BigDecimal orderTotal;
    private List<OrderItemRequest> items;

    public Long getOrderId() {
        return orderId;
    }

    public void setOrderId(Long orderId) {
        this.orderId = orderId;
    }

    public OrderStatus getStatus() {
        return status;
    }

    public void setStatus(OrderStatus status) {
        this.status = status;
    }

    public ProcessStatus getProcessStatus() {
        return processStatus;
    }

    public void setProcessStatus(ProcessStatus processStatus) {
        this.processStatus = processStatus;
    }
    public TrackOrderStatus getTrackOrderStatus() {
        return trackOrderStatus;
    }

    public void setTrackOrderStatus(TrackOrderStatus trackOrderStatus) {
        this.trackOrderStatus = trackOrderStatus;
    }

    public BigDecimal getOrderTotal() {
        return orderTotal;
    }

    public void setOrderTotal(BigDecimal orderTotal) {
        this.orderTotal = orderTotal;
    }

    public List<OrderItemRequest> getItems() {
        return items;
    }

    public void setItems(List<OrderItemRequest> items) {
        this.items = items;
    }
}

