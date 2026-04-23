package com.example;

import java.util.List;

import org.springframework.data.jpa.Database.JpaDatabase;

public interface PaymentTransactionDatabase extends JpaDatabase<PaymentTransaction, Long> {

    List<PaymentTransaction> findByOrderId(Long orderId);
}

