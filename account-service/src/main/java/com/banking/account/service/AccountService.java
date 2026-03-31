package com.banking.account.service;

import com.banking.account.dto.AccountEvent;
import com.banking.account.dto.AccountRequest;
import com.banking.account.dto.AccountResponse;
import com.banking.account.entity.Account;
import com.banking.account.exception.AccountAlreadyExistsException;
import com.banking.account.exception.AccountNotFoundException;
import com.banking.account.kafka.AccountEventProducer;
import com.banking.account.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional
public class AccountService {

    private final AccountRepository accountRepository;
    private final AccountEventProducer eventProducer;

    @Transactional
    public AccountResponse createAccount(AccountRequest request) {
        if (accountRepository.existsByEmail(request.getEmail())) {
            throw new AccountAlreadyExistsException("Account with email " + request.getEmail() + " already exists");
        }

        Account account = Account.builder()
                .customerName(request.getCustomerName())
                .email(request.getEmail())
                .balance(request.getBalance())
                .accountType(request.getAccountType())
                .status(Account.AccountStatus.ACTIVE)
                .build();

        Account saved = accountRepository.save(account);
        log.info("Account created with id: {}", saved.getId());

        eventProducer.publishAccountCreated(buildEvent(saved));
        return AccountResponse.from(saved);
    }

    @Transactional
    @CacheEvict(value = "accounts", key = "#id")
    public AccountResponse updateAccount(String id, AccountRequest request) {
        Account account = findById(id);

        account.setCustomerName(request.getCustomerName());
        account.setEmail(request.getEmail());
        account.setAccountType(request.getAccountType());

        Account updated = accountRepository.save(account);
        log.info("Account updated: {}", updated.getId());

        eventProducer.publishAccountUpdated(buildEvent(updated));
        return AccountResponse.from(updated);
    }

    @Transactional
    @CacheEvict(value = "accounts", key = "#id")
    public AccountResponse updateAccountStatus(String id, Account.AccountStatus status) {
        Account account = findById(id);
        account.setStatus(status);
        Account updated = accountRepository.save(account);

        eventProducer.publishAccountStatusChanged(buildEvent(updated));
        return AccountResponse.from(updated);
    }

    @Transactional(readOnly = true)
    @Cacheable(value = "accounts", key = "#id")
    public AccountResponse getAccountById(String id) {
        return AccountResponse.from(findById(id));
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAllAccounts() {
        return accountRepository.findAll().stream()
                .map(AccountResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getAccountsByStatus(Account.AccountStatus status) {
        return accountRepository.findByStatus(status).stream()
                .map(AccountResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountByEmail(String email) {
        return AccountResponse.from(
                accountRepository.findByEmail(email)
                        .orElseThrow(() -> new AccountNotFoundException("Account with email " + email + " not found"))
        );
    }

    @Transactional
    @CacheEvict(value = "accounts", key = "#id")
    public void deleteAccount(String id) {
        Account account = findById(id);
        account.setStatus(Account.AccountStatus.CLOSED);
        accountRepository.save(account);
        log.info("Account closed: {}", id);
    }

    private Account findById(String id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException("Account not found with id: " + id));
    }

    private AccountEvent buildEvent(Account account) {
        return AccountEvent.builder()
                .accountId(account.getId())
                .customerName(account.getCustomerName())
                .email(account.getEmail())
                .accountType(account.getAccountType())
                .status(account.getStatus().name())
                .timestamp(LocalDateTime.now())
                .build();
    }
}

