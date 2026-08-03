package com.interview.bankapp.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Every successful transfer creates one row here — an audit trail.
 * This shows the interviewer you think about real-world concerns
 * (traceability, debugging production issues) not just "happy path" code.
 */
@Entity
@Table(name = "transactions")
public class Transaction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long fromAccountId;
    private Long toAccountId;
    private BigDecimal amount;
    private LocalDateTime timestamp;

    @Enumerated(EnumType.STRING) // store enum as readable text ("SUCCESS") not a number
    private Status status;

    public enum Status { SUCCESS, FAILED }

    protected Transaction() {
    }

    public Transaction(Long fromAccountId, Long toAccountId, BigDecimal amount, Status status) {
        this.fromAccountId = fromAccountId;
        this.toAccountId = toAccountId;
        this.amount = amount;
        this.status = status;
        this.timestamp = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Long getFromAccountId() { return fromAccountId; }
    public Long getToAccountId() { return toAccountId; }
    public BigDecimal getAmount() { return amount; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public Status getStatus() { return status; }
}
