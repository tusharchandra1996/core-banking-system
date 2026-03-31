package com.banking.account;

import com.banking.account.dto.AccountRequest;
import com.banking.account.dto.AccountResponse;
import com.banking.account.entity.Account;
import com.banking.account.exception.AccountAlreadyExistsException;
import com.banking.account.exception.AccountNotFoundException;
import com.banking.account.kafka.AccountEventProducer;
import com.banking.account.repository.AccountRepository;
import com.banking.account.service.AccountService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceTest {

    @Mock
    private AccountRepository accountRepository;

    @Mock
    private AccountEventProducer eventProducer;

    @InjectMocks
    private AccountService accountService;

    private AccountRequest validRequest;
    private Account savedAccount;

    @BeforeEach
    void setUp() {
        validRequest = AccountRequest.builder()
                .customerName("John Doe")
                .email("john@example.com")
                .balance(BigDecimal.valueOf(1000.00))
                .accountType("SAVINGS")
                .build();

        savedAccount = Account.builder()
                .id("acc-123")
                .customerName("John Doe")
                .email("john@example.com")
                .balance(BigDecimal.valueOf(1000.00))
                .accountType("SAVINGS")
                .status(Account.AccountStatus.ACTIVE)
                .build();
    }

    @Test
    void createAccount_success() {
        when(accountRepository.existsByEmail(anyString())).thenReturn(false);
        when(accountRepository.save(any(Account.class))).thenReturn(savedAccount);
        doNothing().when(eventProducer).publishAccountCreated(any());

        AccountResponse response = accountService.createAccount(validRequest);

        assertThat(response).isNotNull();
        assertThat(response.getId()).isEqualTo("acc-123");
        assertThat(response.getCustomerName()).isEqualTo("John Doe");
        verify(accountRepository).save(any(Account.class));
        verify(eventProducer).publishAccountCreated(any());
    }

    @Test
    void createAccount_duplicateEmail_throwsException() {
        when(accountRepository.existsByEmail(anyString())).thenReturn(true);

        assertThatThrownBy(() -> accountService.createAccount(validRequest))
                .isInstanceOf(AccountAlreadyExistsException.class);

        verify(accountRepository, never()).save(any());
    }

    @Test
    void getAccountById_notFound_throwsException() {
        when(accountRepository.findById(anyString())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> accountService.getAccountById("invalid-id"))
                .isInstanceOf(AccountNotFoundException.class);
    }

    @Test
    void updateAccountStatus_success() {
        when(accountRepository.findById("acc-123")).thenReturn(Optional.of(savedAccount));
        when(accountRepository.save(any())).thenReturn(savedAccount);
        doNothing().when(eventProducer).publishAccountStatusChanged(any());

        AccountResponse response = accountService.updateAccountStatus("acc-123", Account.AccountStatus.INACTIVE);

        assertThat(response).isNotNull();
        verify(eventProducer).publishAccountStatusChanged(any());
    }
}

