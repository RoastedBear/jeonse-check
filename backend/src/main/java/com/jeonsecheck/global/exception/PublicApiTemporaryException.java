package com.jeonsecheck.global.exception;

public class PublicApiTemporaryException extends RuntimeException {
    public PublicApiTemporaryException(String message) {
        super(message);
    }

    public PublicApiTemporaryException(String message, Throwable cause) {
        super(message, cause);
    }
}
