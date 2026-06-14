package com.example.paymentservice.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import com.example.paymentservice.domain.BankAccount;

public interface BankAccountDatabase extends JpaRepository<BankAccount, Long> {
}
