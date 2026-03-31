package com.banking.transaction.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;

import java.math.BigDecimal;
import java.util.Map;

/**
 * HTTP client for account-service balance operations.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AccountServiceClient {

    private final WebClient.Builder webClientBuilder;

    @Value("${services.account-service.url:http://localhost:8081}")
    private String accountServiceUrl;

    public void creditAccount(String accountId, BigDecimal amount) {
        log.debug("Crediting account {} by {}", accountId, amount);
        webClientBuilder.build()
                .patch()
                .uri(accountServiceUrl + "/api/v1/accounts/{id}/balance/credit", accountId)
                .bodyValue(Map.of("amount", amount))
                .retrieve()
                .bodyToMono(Void.class)
                .block();
    }

    public void debitAccount(String accountId, BigDecimal amount) {
        log.debug("Debiting account {} by {}", accountId, amount);
        webClientBuilder.build()
                .patch()
                .uri(accountServiceUrl + "/api/v1/accounts/{id}/balance/debit", accountId)
                .bodyValue(Map.of("amount", amount))
                .retrieve()
                .bodyToMono(Void.class)
                .block();
    }
}

