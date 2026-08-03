package com.interview.bankapp.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

/**
 * This class represents ONE ROW in the "accounts" SQL table.
 * This mapping between a Java class and a SQL table is called ORM
 * (Object Relational Mapping), done here via JPA/Hibernate.
 *
 * INTERVIEW TALKING POINT: "I used JPA/Hibernate so I don't hand-write SQL
 * for basic CRUD — Hibernate generates it. But I know the underlying SQL:
 * this annotation set generates roughly:
 *   CREATE TABLE accounts (
 *     id BIGINT AUTO_INCREMENT PRIMARY KEY,
 *     holder_name VARCHAR(255) NOT NULL,
 *     balance DECIMAL(19,2) NOT NULL,
 *     version BIGINT
 *   );
 */
@Entity                      // Tells Hibernate: "this class maps to a SQL table"
@Table(name = "accounts")    // Explicit table name (optional; defaults to class name)
public class Account {

    @Id // Marks this field as the PRIMARY KEY
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    // IDENTITY -> let the SQL database auto-increment the id (like MySQL AUTO_INCREMENT)
    private Long id;

    @Column(name = "holder_name", nullable = false)
    private String holderName;

    // BigDecimal, NOT double/float, for money. Interviewers love this detail:
    // floating point (double) has rounding errors that are unacceptable for currency.
    @Column(nullable = false)
    private BigDecimal balance;

    /**
     * OPTIMISTIC LOCKING FIELD.
     * @Version tells Hibernate to auto-manage a "version" column.
     * Every UPDATE checks: "is the version in the DB still what I last read?"
     * If another thread/transaction updated it in between, this UPDATE fails
     * with an OptimisticLockException instead of silently overwriting data.
     *
     * INTERVIEW TALKING POINT: This is a SQL/Hibernate-level tool for handling
     * concurrent updates safely — separate from, but related to, the in-memory
     * `synchronized` locking we do in AccountService for transfers.
     */
    @Version
    private Long version;

    // JPA REQUIRES a no-arg constructor (it uses reflection to create objects)
    protected Account() {
    }

    public Account(String holderName, BigDecimal balance) {
        this.holderName = holderName;
        this.balance = balance;
    }

    // --- Getters and setters: Hibernate + Jackson (JSON conversion) use these ---
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getHolderName() { return holderName; }
    public void setHolderName(String holderName) { this.holderName = holderName; }

    public BigDecimal getBalance() { return balance; }
    public void setBalance(BigDecimal balance) { this.balance = balance; }

    public Long getVersion() { return version; }
}
