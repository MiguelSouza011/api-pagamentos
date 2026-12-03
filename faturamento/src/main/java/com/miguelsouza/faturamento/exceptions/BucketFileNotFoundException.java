package com.miguelsouza.faturamento.exceptions;

public class BucketFileNotFoundException extends RuntimeException {

    public BucketFileNotFoundException(String message) {
        super(message);
    }
}