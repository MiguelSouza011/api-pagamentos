package com.miguelsouza.faturamento.validator;

public interface FileValidator<T> {

    void validate(T file);
}
