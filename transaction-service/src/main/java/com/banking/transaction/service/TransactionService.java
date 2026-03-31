package com.banking.transaction.service;

import com.banking.transaction.dto.TransactionEvent;
import com.banking.transaction.dto.TransactionRequest;
import com.banking.transaction.dto.TransactionResponse;
import com.banking.transaction.entity.Transaction;
import com.banking.transaction.exception.InsufficientFundsException;
import com.banking.transaction.exception.TransactionNotFoundException;
import com.banking.transaction.kafka.TransactionEventProducer;
import com.banking.transaction.repository.TransactionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class TransactionService {

    private final TransactionRepository transactionRepository;
    private final TransactionEventProducer eventProducer;
    private final SagaOrchestrationService sagaOrchestrationService;

    @Transactional
    public TransactionResponse deposit(TransactionRequest request) {
        Transaction txn = Transaction.builder()
                .accountId(request.getAccountId())
                .amount(request.getAmount())
                .type(Transaction.TransactionType.DEPOSIT)
                .status(Transaction.TransactionStatus.PENDING)
                .description(request.getDescription())
                .sagaId(UUID.randomUUID().toString())
                .build();

        Transaction saved = transactionRepository.save(txn);
        log.info("Deposit initiated: txnId={} accountId={} amount={}", saved.getId(), saved.getAccountId(), saved.getAmount());

        sagaOrchestrationService.executeDepositSaga(saved);
        return TransactionResponse.from(transactionRepository.findById(saved.getId()).orElse(saved));
    }

    @Transactional
    public TransactionResponse withdraw(TransactionRequest request) {
        Transaction txn = Transaction.builder()
                .accountId(request.getAccountId())
                .amount(request.getAmount())
                .type(Transaction.TransactionType.WITHDRAWAL)
                .status(Transaction.TransactionStatus.PENDING)
                .description(request.getDescription())
                .sagaId(UUID.randomUUID().toString())
                .build();

        Transaction saved = transactionRepository.save(txn);
        log.info("Withdrawal initiated: txnId={} accountId={} amount={}", saved.getId(), saved.getAccountId(), saved.getAmount());

        sagaOrchestrationService.executeWithdrawalSaga(saved);
        return TransactionResponse.from(transactionRepository.findById(saved.getId()).orElse(saved));
    }

    @Transactional
    public TransactionResponse transfer(TransactionRequest request) {
        if (request.getTargetAccountId() == null || request.getTargetAccountId().isBlank()) {
            throw new IllegalArgumentException("Target account ID is required for transfers");
        }

        Transaction txn = Transaction.builder()
                .accountId(request.getAccountId())
                .targetAccountId(request.getTargetAccountId())
                .amount(request.getAmount())
                .type(Transaction.TransactionType.TRANSFER)
                .status(Transaction.TransactionStatus.PENDING)
                .description(request.getDescription())
                .sagaId(UUID.randomUUID().toString())
                .build();

        Transaction saved = transactionRepository.save(txn);
        log.info("Transfer initiated: txnId={} from={} to={} amount={}", saved.getId(),
                saved.getAccountId(), saved.getTargetAccountId(), saved.getAmount());

        sagaOrchestrationService.executeTransferSaga(saved);
        return TransactionResponse.from(transactionRepository.findById(saved.getId()).orElse(saved));
    }

    @Transactional(readOnly = true)
    public TransactionResponse getTransactionById(String id) {
        return TransactionResponse.from(
                transactionRepository.findById(id)
                        .orElseThrow(() -> new TransactionNotFoundException("Transaction not found: " + id))
        );
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionsByAccount(String accountId) {
        return transactionRepository.findByAccountIdOrderByTimestampDesc(accountId)
                .stream().map(TransactionResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> getTransactionsByAccountAndDateRange(
            String accountId, LocalDateTime from, LocalDateTime to) {
        return transactionRepository
                .findByAccountIdAndTimestampBetweenOrderByTimestampDesc(accountId, from, to)
                .stream().map(TransactionResponse::from).toList();
    }

    public TransactionEvent buildEvent(Transaction txn) {
        return TransactionEvent.builder()
                .transactionId(txn.getId())
                .accountId(txn.getAccountId())
                .targetAccountId(txn.getTargetAccountId())
                .amount(txn.getAmount())
                .transactionType(txn.getType().name())
                .status(txn.getStatus().name())
                .sagaId(txn.getSagaId())
                .timestamp(LocalDateTime.now())
                .build();
    }
}

