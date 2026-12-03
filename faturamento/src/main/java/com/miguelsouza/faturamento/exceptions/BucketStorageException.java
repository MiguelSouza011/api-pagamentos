package com.miguelsouza.faturamento.exceptions;

public class BucketStorageException extends RuntimeException {

    public BucketStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}