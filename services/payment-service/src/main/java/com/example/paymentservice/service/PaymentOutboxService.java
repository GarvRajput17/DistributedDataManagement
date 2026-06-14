package com.example.paymentservice.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.paymentservice.domain.PaymentOutboxEvent;
import com.example.paymentservice.domain.PaymentOutboxEventStatus;
import com.example.paymentservice.repo.PaymentOutboxEventRepository;

@Service
public class PaymentOutboxService {
    private static final Logger log = LoggerFactory.getLogger(PaymentOutboxService.class);
    private static final int CLAIM_BATCH_SIZE = 100;
    private static final long LEASE_SECONDS = 30;

    private final PaymentOutboxEventRepository outboxEventRepository;
    private final org.springframework.kafka.core.KafkaTemplate<String, String> kafkaTemplate;
    private final String workerId = "payment-" + UUID.randomUUID();

    public PaymentOutboxService(PaymentOutboxEventRepository outboxEventRepository,
                                org.springframework.kafka.core.KafkaTemplate<String, String> kafkaTemplate) {
        this.outboxEventRepository = outboxEventRepository;
        this.kafkaTemplate = kafkaTemplate;
    }

    @Transactional
    public void enqueuePaymentEvent(Long orderId, String eventType, String payload) {
        outboxEventRepository.save(new PaymentOutboxEvent("ORDER_SAGA", orderId, eventType, payload));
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
        List<PaymentOutboxEvent> events = outboxEventRepository.findAllById(ids);
        for (PaymentOutboxEvent event : events) {
            if (event.isClaimable(now)) {
                event.markInProgress(workerId, leaseUntil);
            }
        }
        outboxEventRepository.saveAll(events);
        return ids;
    }

    @Transactional
    public void processClaimedEvent(Long eventId) {
        PaymentOutboxEvent event = outboxEventRepository.findById(eventId).orElse(null);
        if (event == null || event.getStatus() != PaymentOutboxEventStatus.IN_PROGRESS || !workerId.equals(event.getLockedBy())) {
            return;
        }
        try {
            String topic = "payment-events";
            String key = event.getAggregateId().toString();
            String message = String.format("{\"orderId\":%d, \"type\":\"%s\", \"payload\":\"%s\"}", 
                                           event.getAggregateId(), event.getEventType(), event.getPayload());
            
            kafkaTemplate.send(topic, key, message).get();

            log.info("Published payment outbox event to Kafka: topic={}, orderId={}, type={}",
                    topic, event.getAggregateId(), event.getEventType());
            event.markPublished();
        } catch (Exception ex) {
            log.error("Failed to publish payment outbox event: {}", ex.getMessage());
            event.markRetryableFailure(ex.getMessage());
        }
        outboxEventRepository.save(event);
    }
}

