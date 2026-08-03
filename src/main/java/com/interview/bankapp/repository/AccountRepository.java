package com.interview.bankapp.repository;

import com.interview.bankapp.model.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;

/**
 * INTERVIEW TALKING POINT (this file is short but IMPORTANT to explain well):
 *
 * By simply EXTENDING JpaRepository<Account, Long>, Spring Data JPA generates
 * an implementation of this interface AT RUNTIME (using a dynamic proxy) that
 * already gives us, for free, without writing any SQL:
 *   save(account)        -> INSERT or UPDATE
 *   findById(id)          -> SELECT * FROM accounts WHERE id = ?
 *   findAll()             -> SELECT * FROM accounts
 *   deleteById(id)        -> DELETE FROM accounts WHERE id = ?
 *
 * <Account, Long> means: "the entity is Account, and its primary key type is Long".
 */
public interface AccountRepository extends JpaRepository<Account, Long> {

    /**
     * PESSIMISTIC LOCKING.
     * This is the SQL/DB-level equivalent of "synchronized" but across
     * multiple application instances (not just multiple threads in one JVM).
     *
     * Under the hood, Hibernate turns this into something like:
     *   SELECT * FROM accounts WHERE id = ? FOR UPDATE
     * The "FOR UPDATE" clause tells the SQL database: lock this row so no
     * other transaction can read-and-modify it until my transaction commits.
     *
     * INTERVIEW TALKING POINT: "I used this to prevent the classic
     * double-spend / lost-update problem: two simultaneous transfers reading
     * the same starting balance and both deducting from it, causing the
     * final balance to be wrong."
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT a FROM Account a WHERE a.id = :id")
    Optional<Account> findByIdForUpdate(@Param("id") Long id);
}
