package com.example.orderservice.service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.orderservice.client.InventoryClient;
import com.example.orderservice.client.PaymentClient;
import com.example.orderservice.domain.CompensationTask;
import com.example.orderservice.domain.CompensationTaskStatus;
import com.example.orderservice.domain.CompensationTaskType;
import com.example.orderservice.domain.Order;
import com.example.orderservice.domain.OrderItem;
import com.example.orderservice.repo.CompensationTaskRepository;

@Service
public class CompensationService {
    private final CompensationTaskRepository compensationTaskRepository;
    private final PaymentClient paymentClient;
    private final InventoryClient inventoryClient;

    public CompensationService(CompensationTaskRepository compensationTaskRepository,
                               PaymentClient paymentClient,
                               InventoryClient inventoryClient) {
        this.compensationTaskRepository = compensationTaskRepository;
        this.paymentClient = paymentClient;
        this.inventoryClient = inventoryClient;
    }

    @Transactional
    public void enqueueShipmentFailureCompensations(Order order) {
        List<CompensationTask> tasks = new ArrayList<>();
        tasks.add(CompensationTask.refundPayment(order.getId()));
        for (OrderItem item : order.getItems()) {
            tasks.add(CompensationTask.releaseStock(order.getId(), item.getProductId(), item.getQuantity()));
        }
        compensationTaskRepository.saveAll(tasks);
    }

    @Transactional
    public void enqueueRecoveryCompensationsIfMissing(Order order) {
        if (compensationTaskRepository.existsByOrderIdAndStatus(order.getId(), CompensationTaskStatus.PENDING)) {
            return;
        }
        enqueueShipmentFailureCompensations(order);
    }

    @Transactional
    public void processPendingForOrder(Long orderId) {
        List<CompensationTask> pendingTasks =
                compensationTaskRepository.findByOrderIdAndStatus(orderId, CompensationTaskStatus.PENDING);
        for (CompensationTask task : pendingTasks) {
            processTask(task);
        }
    }

    @Scheduled(fixedDelay = 15000)
    @Transactional
    public void retryPendingCompensations() {
        List<CompensationTask> readyTasks = compensationTaskRepository
                .findTop100ByStatusAndNextAttemptAtBeforeOrderByNextAttemptAtAsc(
                        CompensationTaskStatus.PENDING, Instant.now());
        for (CompensationTask task : readyTasks) {
            processTask(task);
        }
    }

    private void processTask(CompensationTask task) {
        try {
            if (task.getTaskType() == CompensationTaskType.REFUND_PAYMENT) {
                paymentClient.refund(task.getOrderId());
            } else if (task.getTaskType() == CompensationTaskType.RELEASE_STOCK) {
                inventoryClient.release(task.getOrderId(), task.getProductId(), task.getQuantity());
            }
            task.markCompleted();
        } catch (Exception ex) {
            task.markRetryableFailure(ex);
        }
        compensationTaskRepository.save(task);
    }
}

