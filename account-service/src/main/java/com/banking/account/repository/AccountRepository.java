package com.banking.account.repository;

import com.banking.account.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AccountRepository extends JpaRepository<Account, String> {

    Optional<Account> findByEmail(String email);

    List<Account> findByStatus(Account.AccountStatus status);

    List<Account> findByCustomerNameContainingIgnoreCase(String customerName);

    @Query("SELECT a FROM Account a WHERE a.accountType = :accountType AND a.status = 'ACTIVE'")
    List<Account> findActiveByAccountType(String accountType);

    boolean existsByEmail(String email);
}

