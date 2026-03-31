package com.banking.transaction.service;

import com.banking.transaction.entity.Transaction;
import com.banking.transaction.kafka.TransactionEventProducer;
import com.banking.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Saga Orchestration Service for distributed transaction consistency.
 *
 * Each saga step:
 *   1. Validates pre-conditions
 *   2. Executes local transaction update
 *   3. Publishes domain event to Kafka
 *   4. On failure: runs compensation (rollback logic)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SagaOrchestrationService {

    private final TransactionRepository transactionRepository;
    private final TransactionEventProducer eventProducer;
    private final AccountServiceClient accountServiceClient;

    @Async
    @Transactional
    public void executeDepositSaga(Transaction txn) {
        log.info("Starting DEPOSIT saga: sagaId={}", txn.getSagaId());
        try {
            // Step 1: Credit the account via account-service
            accountServiceClient.creditAccount(txn.getAccountId(), txn.getAmount());

            // Step 2: Mark transaction COMPLETED
            updateStatus(txn, Transaction.TransactionStatus.COMPLETED, null);
            eventProducer.publishTransactionCompleted(buildEvent(txn, "COMPLETED"));
            log.info("DEPOSIT saga COMPLETED: sagaId={}", txn.getSagaId());

        } catch (Exception ex) {
            log.error("DEPOSIT saga FAILED: sagaId={} reason={}", txn.getSagaId(), ex.getMessage());
            // Compensation: mark FAILED (no reversal needed for deposit failure before credit)
            updateStatus(txn, Transaction.TransactionStatus.FAILED, ex.getMessage());
            eventProducer.publishTransactionFailed(buildEvent(txn, "FAILED"));
        }
    }

    @Async
    @Transactional
    public void executeWithdrawalSaga(Transaction txn) {
        log.info("Starting WITHDRAWAL saga: sagaId={}", txn.getSagaId());
        try {
            // Step 1: Debit the account
            accountServiceClient.debitAccount(txn.getAccountId(), txn.getAmount());

            updateStatus(txn, Transaction.TransactionStatus.COMPLETED, null);
            eventProducer.publishTransactionCompleted(buildEvent(txn, "COMPLETED"));
            log.info("WITHDRAWAL saga COMPLETED: sagaId={}", txn.getSagaId());

        } catch (Exception ex) {
            log.error("WITHDRAWAL saga FAILED: sagaId={} reason={}", txn.getSagaId(), ex.getMessage());
            updateStatus(txn, Transaction.TransactionStatus.FAILED, ex.getMessage());
            eventProducer.publishTransactionFailed(buildEvent(txn, "FAILED"));
        }
    }

    @Async
    @Transactional
    public void executeTransferSaga(Transaction txn) {
        log.info("Starting TRANSFER saga: sagaId={}", txn.getSagaId());
        boolean debitApplied = false;
        try {
            // Step 1: Debit source account
            accountServiceClient.debitAccount(txn.getAccountId(), txn.getAmount());
            debitApplied = true;

            // Step 2: Credit target account
            accountServiceClient.creditAccount(txn.getTargetAccountId(), txn.getAmount());

            updateStatus(txn, Transaction.TransactionStatus.COMPLETED, null);
            eventProducer.publishTransactionCompleted(buildEvent(txn, "COMPLETED"));
            log.info("TRANSFER saga COMPLETED: sagaId={}", txn.getSagaId());

        } catch (Exception ex) {
            log.error("TRANSFER saga FAILED: sagaId={} reason={}", txn.getSagaId(), ex.getMessage());

            // Compensation step: reverse the debit if it was applied
            if (debitApplied) {
                try {
                    log.info("Compensating TRANSFER: re-crediting source account={}", txn.getAccountId());
                    accountServiceClient.creditAccount(txn.getAccountId(), txn.getAmount());
                    updateStatus(txn, Transaction.TransactionStatus.COMPENSATED, ex.getMessage());
                    eventProducer.publishTransactionCompensated(buildEvent(txn, "COMPENSATED"));
                } catch (Exception compensationEx) {
                    log.error("Compensation FAILED for sagaId={}: {}", txn.getSagaId(), compensationEx.getMessage());
                    updateStatus(txn, Transaction.TransactionStatus.FAILED,
                            "Compensation failed: " + compensationEx.getMessage());
                }
            } else {
                updateStatus(txn, Transaction.TransactionStatus.FAILED, ex.getMessage());
                eventProducer.publishTransactionFailed(buildEvent(txn, "FAILED"));
            }
        }
    }

    private void updateStatus(Transaction txn, Transaction.TransactionStatus status, String failureReason) {
        txn.setStatus(status);
        txn.setFailureReason(failureReason);
        transactionRepository.save(txn);
    }

    private com.banking.transaction.dto.TransactionEvent buildEvent(Transaction txn, String status) {
        return com.banking.transaction.dto.TransactionEvent.builder()
                .transactionId(txn.getId())
                .accountId(txn.getAccountId())
                .targetAccountId(txn.getTargetAccountId())
                .amount(txn.getAmount())
                .transactionType(txn.getType().name())
                .status(status)
                .sagaId(txn.getSagaId())
                .timestamp(LocalDateTime.now())
                .build();
    }
}

