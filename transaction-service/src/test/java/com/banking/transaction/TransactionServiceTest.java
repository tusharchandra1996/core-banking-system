package com.banking.transaction;

import com.banking.transaction.dto.TransactionRequest;
import com.banking.transaction.entity.Transaction;
import com.banking.transaction.kafka.TransactionEventProducer;
import com.banking.transaction.repository.TransactionRepository;
import com.banking.transaction.service.AccountServiceClient;
import com.banking.transaction.service.SagaOrchestrationService;
import com.banking.transaction.service.TransactionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock TransactionRepository transactionRepository;
    @Mock TransactionEventProducer eventProducer;
    @Mock SagaOrchestrationService sagaOrchestrationService;

    @InjectMocks TransactionService transactionService;

    private Transaction savedTransaction;

    @BeforeEach
    void setUp() {
        savedTransaction = Transaction.builder()
                .id("txn-001")
                .accountId("acc-123")
                .amount(BigDecimal.valueOf(500))
                .type(Transaction.TransactionType.DEPOSIT)
                .status(Transaction.TransactionStatus.PENDING)
                .sagaId("saga-001")
                .build();
    }

    @Test
    void deposit_createsTransaction() {
        when(transactionRepository.save(any())).thenReturn(savedTransaction);
        when(transactionRepository.findById("txn-001")).thenReturn(Optional.of(savedTransaction));
        doNothing().when(sagaOrchestrationService).executeDepositSaga(any());

        var req = TransactionRequest.builder()
                .accountId("acc-123").amount(BigDecimal.valueOf(500)).type("DEPOSIT").build();

        var response = transactionService.deposit(req);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo("txn-001");
        verify(transactionRepository).save(any());
        verify(sagaOrchestrationService).executeDepositSaga(any());
    }

    @Test
    void transfer_requiresTargetAccount() {
        var req = TransactionRequest.builder()
                .accountId("acc-123").amount(BigDecimal.valueOf(200)).type("TRANSFER").build();

        org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> transactionService.transfer(req));
    }
}

