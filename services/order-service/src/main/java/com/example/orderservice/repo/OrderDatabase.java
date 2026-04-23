package com.example.orderservice.repo;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.orderservice.domain.Order;
import com.example.orderservice.domain.ProcessStatus;

public interface OrderDatabase extends JpaRepository<Order, Long> {
    List<Order> findTop100ByProcessStatusAndCreatedAtBeforeOrderByCreatedAtAsc(
            ProcessStatus processStatus, Instant createdAt);
}

