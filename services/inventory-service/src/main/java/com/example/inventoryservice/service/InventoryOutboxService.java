package com.example.inventoryservice.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.inventoryservice.domain.InventoryOutboxEvent;
import com.example.inventoryservice.domain.InventoryOutboxEventStatus;
import com.example.inventoryservice.repo.InventoryOutboxEventRepository;

@Service
public class InventoryOutboxService {
    private static final Logger log = LoggerFactory.getLogger(InventoryOutboxService.class);
    private static final int CLAIM_BATCH_SIZE = 100;
    private static final long LEASE_SECONDS = 30;

    private final InventoryOutboxEventRepository outboxEventRepository;
    private final org.springframework.kafka.core.KafkaTemplate<String, String> kafkaTemplate;
    private final String workerId = "inventory-" + UUID.randomUUID();

    public InventoryOutboxService(InventoryOutboxEventRepository outboxEventRepository,
                                  org.springframework.kafka.core.KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional
    public void enqueueStockEvent(Long orderId, String eventType, String payload) {
        outboxEventRepository.save(new InventoryOutboxEvent("ORDER_SAGA", orderId, eventType, payload));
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
        List<InventoryOutboxEvent> events = outboxEventRepository.findAllById(ids);
        for (InventoryOutboxEvent event : events) {
            if (event.isClaimable(now)) {
                event.markInProgress(workerId, leaseUntil);
            }
        }
        outboxEventRepository.saveAll(events);
        return ids;
    }

    @Transactional
    public void processClaimedEvent(Long eventId) {
        InventoryOutboxEvent event = outboxEventRepository.findById(eventId).orElse(null);
        if (event == null || event.getStatus() != InventoryOutboxEventStatus.IN_PROGRESS || !workerId.equals(event.getLockedBy())) {
            return;
        }
        try {
            String topic = "inventory-events";
            String key = event.getAggregateId().toString();
            String message = String.format("{\"orderId\":%d, \"type\":\"%s\", \"payload\":%s}", 
                                           event.getAggregateId(), event.getEventType(), event.getPayload());
            
            kafkaTemplate.send(topic, key, message).get();

            log.info("Published inventory outbox event to Kafka: topic={}, orderId={}, type={}",
                    topic, event.getAggregateId(), event.getEventType());
            event.markPublished();
        } catch (Exception ex) {
            log.error("Failed to publish inventory outbox event: {}", ex.getMessage());
            event.markRetryableFailure(ex.getMessage());
        }
        outboxEventRepository.save(event);
    }
}

