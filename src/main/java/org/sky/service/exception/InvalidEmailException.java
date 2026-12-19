package org.sky.service.exception;

/**
 * Непроверяемое исключение (Unchecked): Email не прошел валидацию по регулярному выражению.
 */
public class InvalidEmailException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public InvalidEmailException(String message) {
        super(message);
    }

    public InvalidEmailException(String message, Throwable cause) {
        super(message, cause);
    }
}
