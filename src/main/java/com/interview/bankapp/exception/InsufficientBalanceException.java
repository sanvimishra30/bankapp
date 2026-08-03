package com.interview.bankapp.exception;

/**
 * Custom (checked-by-choice) exception. We extend RuntimeException so callers
 * aren't forced to write try/catch everywhere (unchecked exception).
 * This is thrown when someone tries to withdraw/transfer more than the balance.
 */
public class InsufficientBalanceException extends RuntimeException {
    public InsufficientBalanceException(String message) {
        super(message);
    }
}
