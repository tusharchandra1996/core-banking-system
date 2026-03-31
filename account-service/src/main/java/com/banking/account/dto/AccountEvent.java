package com.banking.account.dto;

import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountEvent {

    private String eventId;
    private String eventType;
    private String accountId;
    private String customerName;
    private String email;
    private String accountType;
    private String status;
    private LocalDateTime timestamp;
}

