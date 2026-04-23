package com.example.orderservice.repo;

import java.time.Instant;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.orderservice.domain.CompensationTask;
import com.example.orderservice.domain.CompensationTaskStatus;

public interface CompensationTaskRepository extends JpaRepository<CompensationTask, Long> {
    List<CompensationTask> findByOrderIdAndStatus(Long orderId, CompensationTaskStatus status);
    boolean existsByOrderIdAndStatus(Long orderId, CompensationTaskStatus status);

    List<CompensationTask> findTop100ByStatusAndNextAttemptAtBeforeOrderByNextAttemptAtAsc(
            CompensationTaskStatus status, Instant nextAttemptAt);
}

