package com.jeonsecheck.global.exception;

public class PublicApiLimitException extends RuntimeException {
    public PublicApiLimitException(String message) {
        super(message);
    }
}
