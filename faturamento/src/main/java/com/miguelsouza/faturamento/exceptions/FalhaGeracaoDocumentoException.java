package com.miguelsouza.faturamento.exceptions;

public class FalhaGeracaoDocumentoException extends RuntimeException {

    private final String etapa;

    public FalhaGeracaoDocumentoException(
            String message,
            String etapa,
            Throwable cause
    ) {
        super(message, cause);
        this.etapa = etapa;
    }

    public String getEtapa() {
        return etapa;
    }
}
