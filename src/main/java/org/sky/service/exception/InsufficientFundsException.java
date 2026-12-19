package org.sky.service.exception;

/**
 * Проверяемое исключение (Checked): недостаточно баланса или кредитного лимита для списания.
 */
public class InsufficientFundsException extends Exception {
    private static final long serialVersionUID = 1L;

    public InsufficientFundsException(String message) {
        super(message);
    }

    public InsufficientFundsException(String message, Throwable cause) {
        super(message, cause);
    }
}
