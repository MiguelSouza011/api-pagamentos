package com.miguelsouza.faturamento.exceptions;

public class InvalidBucketFileException extends RuntimeException {

    public InvalidBucketFileException(String message) {
        super(message);
    }
}