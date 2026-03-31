package com.banking.transaction.repository;

import com.banking.transaction.entity.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface TransactionRepository extends JpaRepository<Transaction, String> {

    List<Transaction> findByAccountIdOrderByTimestampDesc(String accountId);

    List<Transaction> findByAccountIdAndTypeOrderByTimestampDesc(String accountId, Transaction.TransactionType type);

    List<Transaction> findByAccountIdAndTimestampBetweenOrderByTimestampDesc(
            String accountId, LocalDateTime from, LocalDateTime to);

    List<Transaction> findByStatus(Transaction.TransactionStatus status);

    List<Transaction> findBySagaId(String sagaId);

    @Query("SELECT t FROM Transaction t WHERE t.accountId = :accountId AND t.status = 'COMPLETED'")
    List<Transaction> findCompletedByAccountId(String accountId);
}

