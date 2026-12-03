package com.miguelsouza.pagamentos.model.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum AcaoPagamento {

    APROVAR(StatusPagamento.APROVADO),
    RECUSAR(StatusPagamento.RECUSADO),
    CANCELAR(StatusPagamento.CANCELADO);

    private final StatusPagamento statusDestino;
}
