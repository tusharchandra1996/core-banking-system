package com.banking.payment.service;

import com.banking.payment.entity.Payment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.UUID;

/**
 * Simulated PayPal gateway client.
 */
@Component
@Slf4j
public class PayPalGatewayClient implements GatewayClient {

    @Override
    public String process(Payment payment) {
        log.info("[PAYPAL] Processing payment: ref={} amount={} {}",
                payment.getExternalReference(), payment.getAmount(), payment.getCurrency());
        simulateLatency();
        String txnId = "paypal_txn_" + UUID.randomUUID().toString().replace("-", "");
        log.info("[PAYPAL] Payment processed: gatewayTxnId={}", txnId);
        return txnId;
    }

    @Override
    public void refund(String gatewayTransactionId, BigDecimal amount) {
        log.info("[PAYPAL] Refunding gatewayTxnId={} amount={}", gatewayTransactionId, amount);
        simulateLatency();
        log.info("[PAYPAL] Refund successful for gatewayTxnId={}", gatewayTransactionId);
    }

    @Override
    public String getSupportedGateway() {
        return "PAYPAL";
    }

    private void simulateLatency() {
        try { Thread.sleep(120); } catch (InterruptedException ignored) { Thread.currentThread().interrupt(); }
    }
}

