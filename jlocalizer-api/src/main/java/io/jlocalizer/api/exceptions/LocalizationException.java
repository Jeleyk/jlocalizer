package io.jlocalizer.api.exceptions;

public abstract class LocalizationException extends RuntimeException {
    public LocalizationException(String message) {
        super(message);
    }

    public LocalizationException(String message, Throwable cause) {
        super(message, cause);
    }
} 