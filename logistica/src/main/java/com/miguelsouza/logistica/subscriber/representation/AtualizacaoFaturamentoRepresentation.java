package com.miguelsouza.logistica.subscriber.representation;

import com.miguelsouza.logistica.model.StatusPedido;

public record AtualizacaoFaturamentoRepresentation(
        Long codigo, StatusPedido status, String urlNotaFiscal
) {
}
