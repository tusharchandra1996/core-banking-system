package com.banking.transaction.dto;

import com.banking.transaction.entity.Transaction;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionResponse {

    private String id;
    private String accountId;
    private String targetAccountId;
    private BigDecimal amount;
    private Transaction.TransactionType type;
    private Transaction.TransactionStatus status;
    private String description;
    private String sagaId;
    private String failureReason;
    private LocalDateTime timestamp;

    public static TransactionResponse from(Transaction t) {
        return TransactionResponse.builder()
                .id(t.getId())
                .accountId(t.getAccountId())
                .targetAccountId(t.getTargetAccountId())
                .amount(t.getAmount())
                .type(t.getType())
                .status(t.getStatus())
                .description(t.getDescription())
                .sagaId(t.getSagaId())
                .failureReason(t.getFailureReason())
                .timestamp(t.getTimestamp())
                .build();
    }
}

