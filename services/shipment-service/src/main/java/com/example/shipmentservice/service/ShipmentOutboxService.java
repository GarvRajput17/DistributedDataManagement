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
    private final String workerId = "shipment-" + UUID.randomUUID();

    public ShipmentOutboxService(ShipmentOutboxEventRepository outboxEventRepository) {
        this.outboxEventRepository = outboxEventRepository;
    }

    @Transactional
    public void enqueueShipmentEvent(Long orderId, String eventType, String payload) {
        outboxEventRepository.save(new ShipmentOutboxEvent("SHIPMENT", orderId, eventType, payload));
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
            log.info("Publishing shipment outbox event: orderId={}, type={}, payload={}, worker={}",
                    event.getAggregateId(), event.getEventType(), event.getPayload(), workerId);
            event.markPublished();
        } catch (Exception ex) {
            event.markRetryableFailure(ex.getMessage());
        }
        outboxEventRepository.save(event);
    }
}

