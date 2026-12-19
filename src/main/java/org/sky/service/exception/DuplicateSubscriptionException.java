package org.sky.service.exception;

/**
 * Проверяемое исключение (Checked): попытка зарегистрировать уже существующий Email.
 */
public class DuplicateSubscriptionException extends Exception {
    private static final long serialVersionUID = 1L;

    public DuplicateSubscriptionException(String message) {
        super(message);
    }

    public DuplicateSubscriptionException(String message, Throwable cause) {
        super(message, cause);
    }
}
