package com.miguelsouza.faturamento.exceptions;

public class FalhaGeracaoNotaFiscalException extends RuntimeException {

    private final String etapa;

    public FalhaGeracaoNotaFiscalException(String message, String etapa, Throwable cause) {
        super(message, cause);
        this.etapa = etapa;
    }

    public String getEtapa() {
        return etapa;
    }
}
