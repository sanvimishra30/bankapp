package com.interview.bankapp.repository;

import com.interview.bankapp.model.Transaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TransactionRepository extends JpaRepository<Transaction, Long> {

    // METHOD NAME QUERY GENERATION: Spring Data JPA parses this method NAME
    // and builds the SQL automatically:
    //   SELECT * FROM transactions WHERE from_account_id = ? OR to_account_id = ?
    // We don't write a single line of SQL for this to work.
    List<Transaction> findByFromAccountIdOrToAccountId(Long fromId, Long toId);
}
