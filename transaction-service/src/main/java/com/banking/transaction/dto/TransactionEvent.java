package com.banking.transaction.dto;

import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionEvent {

    private String eventId;
    private String eventType;
    private String transactionId;
    private String accountId;
    private String targetAccountId;
    private BigDecimal amount;
    private String transactionType;
    private String status;
    private String sagaId;
    private LocalDateTime timestamp;
}

