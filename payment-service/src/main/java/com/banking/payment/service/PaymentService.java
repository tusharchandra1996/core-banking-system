package com.banking.payment.service;

import com.banking.payment.dto.PaymentRequest;
import com.banking.payment.dto.PaymentResponse;
import com.banking.payment.entity.Payment;
import com.banking.payment.exception.PaymentNotFoundException;
import com.banking.payment.repository.PaymentRepository;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final GatewayClientFactory gatewayClientFactory;

    @Transactional
    @CircuitBreaker(name = "gatewayCircuitBreaker", fallbackMethod = "initiatePaymentFallback")
    @Retry(name = "gatewayRetry")
    public PaymentResponse initiatePayment(PaymentRequest request) {
        Payment payment = Payment.builder()
                .accountId(request.getAccountId())
                .externalReference(request.getExternalReference())
                .gateway(request.getGateway())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .status(Payment.PaymentStatus.INITIATED)
                .retryCount(0)
                .build();

        Payment saved = paymentRepository.save(payment);
        log.info("Payment initiated: id={} gateway={} amount={}", saved.getId(), saved.getGateway(), saved.getAmount());

        // Delegate to gateway-specific client
        GatewayClient client = gatewayClientFactory.getClient(request.getGateway());
        String gatewayTxnId = client.process(saved);

        saved.setGatewayTransactionId(gatewayTxnId);
        saved.setStatus(Payment.PaymentStatus.COMPLETED);

        return PaymentResponse.from(paymentRepository.save(saved));
    }

    /**
     * Fallback when gateway is unreachable — marks payment as FAILED.
     */
    public PaymentResponse initiatePaymentFallback(PaymentRequest request, Throwable ex) {
        log.error("Gateway circuit open for [{}]: {}", request.getGateway(), ex.getMessage());

        Payment failed = Payment.builder()
                .accountId(request.getAccountId())
                .externalReference(request.getExternalReference())
                .gateway(request.getGateway())
                .amount(request.getAmount())
                .currency(request.getCurrency())
                .status(Payment.PaymentStatus.FAILED)
                .failureCode("GATEWAY_UNAVAILABLE")
                .failureMessage(ex.getMessage())
                .build();

        return PaymentResponse.from(paymentRepository.save(failed));
    }

    @Transactional
    @CircuitBreaker(name = "gatewayCircuitBreaker", fallbackMethod = "refundFallback")
    @Retry(name = "gatewayRetry")
    public PaymentResponse refundPayment(String paymentId) {
        Payment payment = findById(paymentId);

        GatewayClient client = gatewayClientFactory.getClient(payment.getGateway());
        client.refund(payment.getGatewayTransactionId(), payment.getAmount());

        payment.setStatus(Payment.PaymentStatus.REFUNDED);
        return PaymentResponse.from(paymentRepository.save(payment));
    }

    public PaymentResponse refundFallback(String paymentId, Throwable ex) {
        log.error("Refund fallback triggered for paymentId={}: {}", paymentId, ex.getMessage());
        throw new RuntimeException("Refund failed — gateway unavailable: " + ex.getMessage());
    }

    @Transactional(readOnly = true)
    public PaymentResponse getPaymentById(String id) {
        return PaymentResponse.from(findById(id));
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByAccount(String accountId) {
        return paymentRepository.findByAccountIdOrderByCreatedAtDesc(accountId)
                .stream().map(PaymentResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> getPaymentsByStatus(Payment.PaymentStatus status) {
        return paymentRepository.findByStatus(status)
                .stream().map(PaymentResponse::from).toList();
    }

    private Payment findById(String id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + id));
    }
}

