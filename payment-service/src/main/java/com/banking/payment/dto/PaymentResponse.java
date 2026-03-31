package com.banking.payment.dto;

import com.banking.payment.entity.Payment;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentResponse {

    private String id;
    private String accountId;
    private String externalReference;
    private String gateway;
    private BigDecimal amount;
    private String currency;
    private Payment.PaymentStatus status;
    private String gatewayTransactionId;
    private String failureCode;
    private String failureMessage;
    private int retryCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static PaymentResponse from(Payment p) {
        return PaymentResponse.builder()
                .id(p.getId())
                .accountId(p.getAccountId())
                .externalReference(p.getExternalReference())
                .gateway(p.getGateway())
                .amount(p.getAmount())
                .currency(p.getCurrency())
                .status(p.getStatus())
                .gatewayTransactionId(p.getGatewayTransactionId())
                .failureCode(p.getFailureCode())
                .failureMessage(p.getFailureMessage())
                .retryCount(p.getRetryCount())
                .createdAt(p.getCreatedAt())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}

