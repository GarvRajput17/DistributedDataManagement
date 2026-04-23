package com.example.paymentservice.repo;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.example.paymentservice.domain.PaymentOutboxEvent;

public interface PaymentOutboxEventRepository extends JpaRepository<PaymentOutboxEvent, Long> {
    @Query(value = """
            SELECT id
            FROM outbox_events
            WHERE ((status = 'PENDING') OR (status = 'IN_PROGRESS' AND locked_until < now()))
              AND next_attempt_at <= now()
            ORDER BY id
            LIMIT :limit
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    List<Long> lockCandidateIds(@Param("limit") int limit);
}

