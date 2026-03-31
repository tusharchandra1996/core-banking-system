package com.banking.payment.repository;

import com.banking.payment.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, String> {

    List<Payment> findByAccountIdOrderByCreatedAtDesc(String accountId);

    Optional<Payment> findByExternalReference(String externalReference);

    List<Payment> findByStatus(Payment.PaymentStatus status);

    List<Payment> findByGatewayAndStatus(String gateway, Payment.PaymentStatus status);
}

