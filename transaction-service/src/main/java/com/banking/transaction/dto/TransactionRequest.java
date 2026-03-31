package com.banking.transaction.dto;

import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TransactionRequest {

    @NotBlank(message = "Account ID is required")
    private String accountId;

    private String targetAccountId; // required for TRANSFER

    @NotNull(message = "Amount is required")
    @DecimalMin(value = "0.01", message = "Amount must be greater than 0")
    private BigDecimal amount;

    @NotBlank(message = "Transaction type is required")
    private String type; // DEPOSIT, WITHDRAWAL, TRANSFER, PAYMENT

    private String description;
}

