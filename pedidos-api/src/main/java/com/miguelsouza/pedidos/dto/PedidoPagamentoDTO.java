package com.miguelsouza.pedidos.dto;

import com.miguelsouza.pedidos.model.enums.StatusPedido;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(
        name = "PedidoPagamentoDTO",
        description = "Dados resumidos do pedido para operacoes financeiras"
)
public record PedidoPagamentoDTO(

        @Schema(
                description = "Identificador do pedido",
                example = "11"
        )
        Long codigoPedido,

        @Schema(
                description = "Identificador do cliente proprietario",
                example = "7"
        )
        Long codigoCliente,

        @Schema(
                description = "Valor total calculado e persistido pelo servidor",
                example = "150.00"
        )
        BigDecimal total,

        @Schema(
                description = "Estado atual do pedido",
                example = "REALIZADO"
        )
        StatusPedido status

) {
}
