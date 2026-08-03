package com.interview.bankapp.service;

import com.interview.bankapp.exception.AccountNotFoundException;
import com.interview.bankapp.exception.InsufficientBalanceException;
import com.interview.bankapp.model.Account;
import com.interview.bankapp.model.Transaction;
import com.interview.bankapp.repository.AccountRepository;
import com.interview.bankapp.repository.TransactionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * @Service marks this as a Spring-managed "business logic" bean.
 * (@Service, @Repository, @Component are functionally similar — different
 * names just communicate INTENT/LAYER to other developers.)
 *
 * THIS CLASS IS THE HEART OF YOUR "MULTITHREADING" STORY IN THE INTERVIEW.
 */
@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final TransactionRepository transactionRepository;

    /**
     * CONSTRUCTOR INJECTION (preferred over @Autowired on fields).
     * Spring sees this is the only constructor, so when it creates an
     * AccountService bean, it automatically finds the AccountRepository
     * and TransactionRepository beans in its IoC container and passes
     * them in here. You never call "new AccountService(...)" yourself.
     *
     * INTERVIEW TALKING POINT: "I prefer constructor injection over field
     * injection because it makes dependencies explicit, final (immutable),
     * and easy to unit test by just calling `new AccountService(mockRepo, mockRepo2)`."
     */
    public AccountService(AccountRepository accountRepository,
                           TransactionRepository transactionRepository) {
        this.accountRepository = accountRepository;
        this.transactionRepository = transactionRepository;
    }

    /**
     * ONE ReentrantLock PER ACCOUNT ID.
     * Why not just one single global lock for all transfers? Because that
     * would force EVERY transfer in the whole bank to happen one-at-a-time,
     * even if they involve completely unrelated accounts — a huge, needless
     * bottleneck. Instead, we only block transfers that touch the SAME account.
     *
     * ConcurrentHashMap itself is thread-safe for the map operations
     * (multiple threads can safely call computeIfAbsent concurrently).
     */
    private final ConcurrentHashMap<Long, ReentrantLock> accountLocks = new ConcurrentHashMap<>();

    private ReentrantLock lockFor(Long accountId) {
        // computeIfAbsent: "if this key isn't in the map yet, create it atomically"
        // This avoids a check-then-act race condition (two threads both seeing
        // "no lock exists" and both creating separate lock objects).
        return accountLocks.computeIfAbsent(accountId, id -> new ReentrantLock());
    }

    /**
     * TRANSFER MONEY — THE MOST IMPORTANT METHOD IN THE PROJECT.
     *
     * THE PROBLEM THIS SOLVES (say this out loud in the interview):
     * Imagine Account A has balance = 100.
     * Thread 1 wants to withdraw 80. Thread 2 wants to withdraw 90. Both run
     * at the SAME time.
     *   1. Thread 1 reads balance = 100, checks 100 >= 80 -> OK
     *   2. Thread 2 reads balance = 100 (Thread 1 hasn't saved yet!), checks
     *      100 >= 90 -> OK
     *   3. Thread 1 saves balance = 20
     *   4. Thread 2 saves balance = 10
     * Result: 170 was withdrawn from an account that only had 100. This is
     * a RACE CONDITION caused by a "check-then-act" sequence that isn't atomic.
     *
     * THE FIX: lock BOTH accounts involved before checking/updating balances,
     * so only one thread at a time can be inside the critical section for
     * a given account.
     *
     * DEADLOCK RISK & FIX: if Thread 1 transfers A->B and Thread 2
     * simultaneously transfers B->A, and each thread locks its "from" account
     * first, we get a classic deadlock (Thread 1 holds A, waits for B;
     * Thread 2 holds B, waits for A — forever).
     * FIX: always acquire locks in a CONSISTENT GLOBAL ORDER (e.g. lock the
     * account with the smaller ID first), regardless of who is "from" and
     * who is "to". That's what the code below does.
     */
    @Transactional // wraps this method in a single SQL transaction: all-or-nothing.
                    // If an exception is thrown, Spring automatically ROLLS BACK
                    // any DB changes made so far in this method.
    public Transaction transfer(Long fromId, Long toId, BigDecimal amount) {
        if (fromId.equals(toId)) {
            throw new IllegalArgumentException("Cannot transfer to the same account");
        }
        if (amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be positive");
        }

        // Decide lock order by ID to prevent deadlocks (see explanation above)
        Long firstLockId = fromId < toId ? fromId : toId;
        Long secondLockId = fromId < toId ? toId : fromId;

        ReentrantLock firstLock = lockFor(firstLockId);
        ReentrantLock secondLock = lockFor(secondLockId);

        firstLock.lock();     // blocks other threads trying to touch this account
        try {
            secondLock.lock();
            try {
                // --- CRITICAL SECTION: only one thread at a time can be here
                //     for this specific pair of accounts ---
                Account from = accountRepository.findById(fromId)
                        .orElseThrow(() -> new AccountNotFoundException(fromId));
                Account to = accountRepository.findById(toId)
                        .orElseThrow(() -> new AccountNotFoundException(toId));

                if (from.getBalance().compareTo(amount) < 0) {
                    // Log a FAILED transaction for audit purposes, then throw
                    transactionRepository.save(
                            new Transaction(fromId, toId, amount, Transaction.Status.FAILED));
                    throw new InsufficientBalanceException(
                            "Account " + fromId + " has insufficient balance");
                }

                from.setBalance(from.getBalance().subtract(amount));
                to.setBalance(to.getBalance().add(amount));

                accountRepository.save(from); // UPDATE accounts SET balance=? WHERE id=?
                accountRepository.save(to);

                return transactionRepository.save(
                        new Transaction(fromId, toId, amount, Transaction.Status.SUCCESS));
            } finally {
                secondLock.unlock(); // ALWAYS unlock in `finally` so a thrown
            }                        // exception can't leave the lock held forever
        } finally {
            firstLock.unlock();
        }
    }

    @Transactional
    public Account deposit(Long accountId, BigDecimal amount) {
        ReentrantLock lock = lockFor(accountId);
        lock.lock();
        try {
            Account account = accountRepository.findById(accountId)
                    .orElseThrow(() -> new AccountNotFoundException(accountId));
            account.setBalance(account.getBalance().add(amount));
            return accountRepository.save(account);
        } finally {
            lock.unlock();
        }
    }

    public Account getAccount(Long id) {
        return accountRepository.findById(id)
                .orElseThrow(() -> new AccountNotFoundException(id));
    }

    public List<Account> getAllAccounts() {
        return accountRepository.findAll();
    }

    public Account createAccount(String holderName, BigDecimal initialBalance) {
        return accountRepository.save(new Account(holderName, initialBalance));
    }

    public List<Transaction> getHistory(Long accountId) {
        return transactionRepository.findByFromAccountIdOrToAccountId(accountId, accountId);
    }
}
