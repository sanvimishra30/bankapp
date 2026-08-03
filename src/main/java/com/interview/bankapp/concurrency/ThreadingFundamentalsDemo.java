package com.interview.bankapp.concurrency;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/**
 * ============================================================
 * STANDALONE CORE JAVA MULTITHREADING DEMO (no Spring involved)
 * ============================================================
 * Run this directly (it has its own `main`) to show the interviewer
 * you understand multithreading at the LANGUAGE level, separate from
 * any framework. This is a talking-point script, not part of the REST API.
 *
 * Run with:  java -cp target/classes com.interview.bankapp.concurrency.ThreadingFundamentalsDemo
 */
public class ThreadingFundamentalsDemo {

    // shared mutable counter - THIS is what causes race conditions
    private static int unsafeCounter = 0;
    private static int safeCounter = 0;

    // 'synchronized' on a static method locks on the Class object itself,
    // so only ONE thread across the whole JVM can be inside ANY synchronized
    // static method of this class at a time.
    private static synchronized void incrementSafe() {
        safeCounter++;
        // NOTE: even though "safeCounter++" looks like one operation, it's
        // actually THREE steps: read value, add 1, write value back. Without
        // synchronization, two threads can interleave these steps and lose
        // an increment. 'synchronized' makes the whole block atomic.
    }

    private static void incrementUnsafe() {
        unsafeCounter++; // NOT synchronized -> race condition under concurrency
    }

    public static void main(String[] args) throws InterruptedException {

        System.out.println("=== DEMO 1: Race Condition vs synchronized ===");
        raceConditionDemo();

        System.out.println("\n=== DEMO 2: ExecutorService thread pool ===");
        executorServiceDemo();

        System.out.println("\n=== DEMO 3: Producer-Consumer with wait/notify ===");
        producerConsumerDemo();
    }

    /**
     * DEMO 1
     * We spin up 10 threads, each incrementing a counter 1000 times.
     * Expected final value: 10 * 1000 = 10,000.
     * unsafeCounter will almost always end up LESS than 10,000 because of
     * lost updates (race condition). safeCounter will always be exactly 10,000.
     */
    private static void raceConditionDemo() throws InterruptedException {
        Thread[] threads = new Thread[10];

        for (int i = 0; i < 10; i++) {
            // Runnable = a functional interface representing "a task to run".
            // Here we use a lambda instead of implementing Runnable explicitly.
            threads[i] = new Thread(() -> {
                for (int j = 0; j < 1000; j++) {
                    incrementUnsafe();
                    incrementSafe();
                }
            });
        }

        for (Thread t : threads) t.start();   // start() actually spawns a new OS thread
        for (Thread t : threads) t.join();    // join() = "wait here until this thread finishes"

        System.out.println("Expected: 10000");
        System.out.println("unsafeCounter (no synchronization) = " + unsafeCounter + "  <-- likely wrong!");
        System.out.println("safeCounter   (synchronized)       = " + safeCounter + "  <-- always correct");
    }

    /**
     * DEMO 2
     * ExecutorService: the standard, production-grade way to run multiple
     * tasks concurrently WITHOUT manually managing raw Thread objects.
     */
    private static void executorServiceDemo() throws InterruptedException {
        // A pool of 3 reusable worker threads
        ExecutorService executor = Executors.newFixedThreadPool(3);

        for (int i = 1; i <= 6; i++) {
            int taskId = i; // effectively-final copy for use inside the lambda
            executor.submit(() -> {
                System.out.println("Task " + taskId + " running on " + Thread.currentThread().getName());
                try {
                    Thread.sleep(200); // simulate work (e.g. a DB call)
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt(); // best practice: restore interrupt status
                }
            });
        }

        executor.shutdown(); // stop accepting new tasks
        // wait up to 5 seconds for all submitted tasks to finish
        executor.awaitTermination(5, TimeUnit.SECONDS);
        System.out.println("All tasks complete. Notice only 3 threads (pool size) were reused for 6 tasks.");
    }

    /**
     * DEMO 3
     * Classic Producer-Consumer problem using wait()/notify() — this is a
     * favorite interview question to test if you understand INTER-thread
     * communication, not just mutual exclusion.
     *
     * (In real production code you'd usually use BlockingQueue instead of
     * hand-rolled wait/notify — mention that you know the "modern" way too.)
     */
    private static void producerConsumerDemo() throws InterruptedException {
        final Object lock = new Object();
        final java.util.LinkedList<Integer> buffer = new java.util.LinkedList<>();
        final int CAPACITY = 5;

        Thread producer = new Thread(() -> {
            for (int i = 1; i <= 10; i++) {
                synchronized (lock) {
                    // while, not if: guards against "spurious wakeups" and
                    // re-checks the condition after waking up
                    while (buffer.size() == CAPACITY) {
                        try {
                            lock.wait(); // releases the lock and pauses this thread
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }
                    buffer.add(i);
                    System.out.println("Produced: " + i);
                    lock.notifyAll(); // wake up the consumer, which is waiting
                }
            }
        });

        Thread consumer = new Thread(() -> {
            for (int i = 1; i <= 10; i++) {
                synchronized (lock) {
                    while (buffer.isEmpty()) {
                        try {
                            lock.wait();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                        }
                    }
                    int value = buffer.removeFirst();
                    System.out.println("Consumed: " + value);
                    lock.notifyAll(); // wake up the producer, which may be waiting for space
                }
            }
        });

        producer.start();
        consumer.start();
        producer.join();
        consumer.join();
    }
}
