package com.interview.bankapp.service;

import com.interview.bankapp.model.Transaction;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

/**
 * SHOWCASE OF CORE JAVA MULTITHREADING (ExecutorService + Thread Pools +
 * CompletableFuture) APPLIED TO A REAL USE CASE:
 *
 * A bank often needs to process a BATCH of transfers (e.g. payroll: pay 500
 * employees at once). Doing them one after another (sequentially) is slow if
 * each transfer takes even 50ms of DB/network time — 500 * 50ms = 25 seconds.
 * Running them in PARALLEL across multiple threads finishes in a fraction
 * of that time, limited only by how many threads we allow to run at once.
 */
@Service
public class BulkTransferProcessor {

    private final AccountService accountService;

    /**
     * A FIXED THREAD POOL of 8 worker threads.
     *
     * INTERVIEW TALKING POINT — "why not just create a new Thread for every
     * transfer?" Because creating OS threads is expensive (memory + context
     * switching), and with no limit, 10,000 simultaneous transfers could
     * create 10,000 threads and crash the server. A thread POOL reuses a
     * fixed number of worker threads and QUEUES extra work until a thread
     * frees up — this is exactly why we use ExecutorService instead of
     * raw `new Thread(...).start()`.
     */
    private final ExecutorService executor = Executors.newFixedThreadPool(8);

    public BulkTransferProcessor(AccountService accountService) {
        this.accountService = accountService;
    }

    public record TransferRequest(Long fromId, Long toId, BigDecimal amount) {}

    public record TransferResult(TransferRequest request, boolean success, String message) {}

    /**
     * Processes a whole LIST of transfer requests IN PARALLEL and waits for
     * all of them to complete before returning the combined results.
     *
     * CompletableFuture.supplyAsync(...) submits a task to run on our
     * executor's thread pool and immediately returns a "promise" (future)
     * representing a result that will be available later.
     */
    public List<TransferResult> processBatch(List<TransferRequest> requests) {

        // Step 1: submit ALL requests to the thread pool at once (non-blocking).
        // Each one starts running on some available worker thread.
        List<CompletableFuture<TransferResult>> futures = new ArrayList<>();

        for (TransferRequest req : requests) {
            CompletableFuture<TransferResult> future = CompletableFuture.supplyAsync(() -> {
                try {
                    Transaction txn = accountService.transfer(req.fromId(), req.toId(), req.amount());
                    return new TransferResult(req, true,
                            "Success - Transaction ID: " + txn.getId());
                } catch (Exception e) {
                    // We catch exceptions PER TASK so one failed transfer
                    // doesn't abort the entire batch (that's the whole point
                    // of processing them independently/in parallel).
                    return new TransferResult(req, false, "Failed - " + e.getMessage());
                }
            }, executor);

            futures.add(future);
        }

        // Step 2: CompletableFuture.allOf(...) gives us back a future that
        // completes only once EVERY future in the list has completed.
        // .join() blocks the calling (main REST request) thread until then.
        CompletableFuture.allOf(futures.toArray(new CompletableFuture[0])).join();

        // Step 3: collect all the individual results (already computed by now)
        List<TransferResult> results = new ArrayList<>();
        for (CompletableFuture<TransferResult> future : futures) {
            results.add(future.join()); // .join() here returns instantly - already done
        }
        return results;
    }

    /**
     * Gracefully shuts down the thread pool when the Spring app stops.
     * @PreDestroy would also work here via annotation, but this shows you
     * understand that thread pools must be explicitly shut down or the JVM
     * may hang on exit (non-daemon threads keep it alive).
     */
    public void shutdown() {
        executor.shutdown();
    }
}
