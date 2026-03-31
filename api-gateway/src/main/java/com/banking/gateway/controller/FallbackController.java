package com.banking.gateway.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * Fallback controller returned when a downstream service circuit-breaker is open.
 */
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @GetMapping("/accounts")
    public ResponseEntity<Map<String, Object>> accountsFallback() {
        return fallback("account-service");
    }

    @GetMapping("/transactions")
    public ResponseEntity<Map<String, Object>> transactionsFallback() {
        return fallback("transaction-service");
    }

    @GetMapping("/audit")
    public ResponseEntity<Map<String, Object>> auditFallback() {
        return fallback("audit-service");
    }

    @GetMapping("/payments")
    public ResponseEntity<Map<String, Object>> paymentsFallback() {
        return fallback("payment-service");
    }

    private ResponseEntity<Map<String, Object>> fallback(String service) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "status", HttpStatus.SERVICE_UNAVAILABLE.value(),
                "error", "Service Unavailable",
                "message", service + " is temporarily unavailable. Please try again later.",
                "timestamp", Instant.now().toString()
        ));
    }
}

