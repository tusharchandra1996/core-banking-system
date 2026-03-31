package com.banking.payment.service;

import com.banking.payment.entity.Payment;

import java.math.BigDecimal;

/**
 * Strategy interface for external payment gateway clients.
 */
public interface GatewayClient {

    /**
     * Submit a payment to the external gateway.
     * @return gateway transaction ID
     */
    String process(Payment payment);

    /**
     * Refund a previously completed payment.
     */
    void refund(String gatewayTransactionId, BigDecimal amount);

    String getSupportedGateway();
}

