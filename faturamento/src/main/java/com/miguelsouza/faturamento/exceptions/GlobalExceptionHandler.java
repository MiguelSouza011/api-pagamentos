package com.miguelsouza.faturamento.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(InvalidBucketFileException.class)
    public ResponseEntity<String> handleInvalidFile(
            InvalidBucketFileException ex) {

        return ResponseEntity
                .badRequest()
                .body(ex.getMessage());
    }

    @ExceptionHandler(BucketFileNotFoundException.class)
    public ResponseEntity<String> handleFileNotFound(
            BucketFileNotFoundException ex) {

        return ResponseEntity
                .notFound()
                .build();
    }

    @ExceptionHandler(BucketStorageException.class)
    public ResponseEntity<String> handleStorageException(
            BucketStorageException ex) {

        return ResponseEntity
                .status(HttpStatus.SERVICE_UNAVAILABLE)
                .body("Storage service unavailable");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<String> handleGenericException(
            Exception ex) {

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("An unexpected error occurred");
    }
}
