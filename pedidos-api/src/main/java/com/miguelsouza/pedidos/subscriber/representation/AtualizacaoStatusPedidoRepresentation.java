package com.miguelsouza.pedidos.subscriber.representation;

import com.miguelsouza.pedidos.model.enums.StatusPedido;

public record AtualizacaoStatusPedidoRepresentation(
        Long codigo, StatusPedido status, String urlNotaFiscal, String codigoRastreio
) {
}
