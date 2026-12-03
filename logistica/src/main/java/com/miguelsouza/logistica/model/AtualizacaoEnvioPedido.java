package com.miguelsouza.logistica.model;

public record AtualizacaoEnvioPedido(
        Long codigo, StatusPedido status, String codigoRastreio
) {
}
