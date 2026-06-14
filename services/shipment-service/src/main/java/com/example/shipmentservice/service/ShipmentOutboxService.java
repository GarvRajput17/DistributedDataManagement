package com.example.shipmentservice.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.shipmentservice.domain.ShipmentOutboxEvent;
import com.example.shipmentservice.domain.ShipmentOutboxEventStatus;
import com.example.shipmentservice.repo.ShipmentOutboxEventRepository;

@Service
public class ShipmentOutboxService {
    private static final Logger log = LoggerFactory.getLogger(ShipmentOutboxService.class);
    private static final int CLAIM_BATCH_SIZE = 100;
    private static final long LEASE_SECONDS = 30;

    private final ShipmentOutboxEventRepository outboxEventRepository;
    private final org.springframework.kafka.core.KafkaTemplate<String, String> kafkaTemplate;
    private final String workerId = "shipment-" + UUID.randomUUID();

    public ShipmentOutboxService(ShipmentOutboxEventRepository outboxEventRepository,
                                 org.springframework.kafka.core.KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional
    public void enqueueShipmentEvent(Long orderId, String eventType, String payload) {
        outboxEventRepository.save(new ShipmentOutboxEvent("ORDER_SAGA", orderId, eventType, payload));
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
        List<ShipmentOutboxEvent> events = outboxEventRepository.findAllById(ids);
        for (ShipmentOutboxEvent event : events) {
            if (event.isClaimable(now)) {
                event.markInProgress(workerId, leaseUntil);
            }
        }
        outboxEventRepository.saveAll(events);
        return ids;
    }

    @Transactional
    public void processClaimedEvent(Long eventId) {
        ShipmentOutboxEvent event = outboxEventRepository.findById(eventId).orElse(null);
        if (event == null || event.getStatus() != ShipmentOutboxEventStatus.IN_PROGRESS || !workerId.equals(event.getLockedBy())) {
            return;
        }
        try {
            String topic = "shipment-events";
            String key = event.getAggregateId().toString();
            String message = String.format("{\"orderId\":%d, \"type\":\"%s\", \"payload\":\"%s\"}", 
                                           event.getAggregateId(), event.getEventType(), event.getPayload());
            
            kafkaTemplate.send(topic, key, message).get();

            log.info("Published shipment outbox event to Kafka: topic={}, orderId={}, type={}",
                    topic, event.getAggregateId(), event.getEventType());
            event.markPublished();
        } catch (Exception ex) {
            log.error("Failed to publish shipment outbox event: {}", ex.getMessage());
            event.markRetryableFailure(ex.getMessage());
        }
        outboxEventRepository.save(event);
    }
}

