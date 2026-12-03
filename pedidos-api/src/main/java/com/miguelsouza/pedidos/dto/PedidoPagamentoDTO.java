package com.miguelsouza.pedidos.dto;

import com.miguelsouza.pedidos.model.enums.StatusPedido;

import java.math.BigDecimal;

public record PedidoPagamentoDTO(

        Long codigoPedido,
        Long codigoCliente,
        BigDecimal total,
        StatusPedido status

) {
}
