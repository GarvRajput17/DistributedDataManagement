package com.example.orderservice.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.orderservice.domain.OutboxEvent;
import com.example.orderservice.domain.OutboxEventStatus;
import com.example.orderservice.repo.OutboxEventRepository;

@Service
public class OutboxService {
    private static final Logger log = LoggerFactory.getLogger(OutboxService.class);
    private static final int CLAIM_BATCH_SIZE = 100;
    private static final long LEASE_SECONDS = 30;

    private final OutboxEventRepository outboxEventRepository;
    private final String workerId = "order-" + UUID.randomUUID();

    public OutboxService(OutboxEventRepository outboxEventRepository) {
        this.outboxEventRepository = outboxEventRepository;
    }

    @Transactional
    public void enqueueOrderEvent(Long orderId, String eventType, String payload) {
        outboxEventRepository.save(new OutboxEvent("ORDER", orderId, eventType, payload));
    }

    @Scheduled(fixedDelay = 5000)
    public void publishPendingEvents() {
        List<Long> claimedIds = claimNextBatch();
        for (Long id : claimedIds) {
            processClaimedEvent(id);
        }
    }

    @Transactional
    public List<Long> claimNextBatch() {
        List<Long> ids = outboxEventRepository.lockCandidateIds(CLAIM_BATCH_SIZE);
        if (ids.isEmpty()) {
            return ids;
        }
        Instant now = Instant.now();
        Instant leaseUntil = now.plusSeconds(LEASE_SECONDS);
        List<OutboxEvent> events = outboxEventRepository.findAllById(ids);
        for (OutboxEvent event : events) {
            if (event.isClaimable(now)) {
                event.markInProgress(workerId, leaseUntil);
            }
        }
        outboxEventRepository.saveAll(events);
        return ids;
    }

    @Transactional
    public void processClaimedEvent(Long eventId) {
        OutboxEvent event = outboxEventRepository.findById(eventId).orElse(null);
        if (event == null || event.getStatus() != OutboxEventStatus.IN_PROGRESS || !workerId.equals(event.getLockedBy())) {
            return;
        }
        try {
            // placeholder publish; can be replaced by Kafka/Rabbit producer.
            log.info("Publishing outbox event: orderId={}, type={}, payload={}, worker={}",
                    event.getAggregateId(), event.getEventType(), event.getPayload(), workerId);
            event.markPublished();
        } catch (Exception ex) {
            event.markRetryableFailure(ex.getMessage());
        }
        outboxEventRepository.save(event);
    }
}

