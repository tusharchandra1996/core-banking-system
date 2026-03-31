package com.banking.payment.service;

import com.banking.payment.entity.Payment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Simulated Stripe gateway client.
 */
@Component
@Slf4j
public class StripeGatewayClient implements GatewayClient {

    @Override
    public String process(Payment payment) {
        log.info("[STRIPE] Processing payment: ref={} amount={} {}",
                payment.getExternalReference(), payment.getAmount(), payment.getCurrency());
        // Simulate external HTTP call to Stripe API
        simulateLatency();
        String txnId = "stripe_txn_" + UUID.randomUUID().toString().replace("-", "");
        log.info("[STRIPE] Payment processed successfully: gatewayTxnId={}", txnId);
        return txnId;
    }

    @Override
    public void refund(String gatewayTransactionId, BigDecimal amount) {
        log.info("[STRIPE] Refunding gatewayTxnId={} amount={}", gatewayTransactionId, amount);
        simulateLatency();
        log.info("[STRIPE] Refund successful for gatewayTxnId={}", gatewayTransactionId);
    }

    @Override
    public String getSupportedGateway() {
        return "STRIPE";
    }

    private void simulateLatency() {
        try { Thread.sleep(100); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
    }
}

