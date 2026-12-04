package com.miguelsouza.pedidos.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(description = "Item solicitado para criacao do pedido")
public record ItemPedidoDTO(

        @NotNull(message = "Codigo do produto e obrigatorio")
        @Positive(message = "Codigo do produto deve ser positivo")
        @Schema(
                description = "Identificador do produto no catalogo",
                example = "1",
                minimum = "1",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Long codigoProduto,

        @NotNull(message = "Quantidade e obrigatoria")
        @Positive(message = "Quantidade deve ser positiva")
        @Max(
                value = 1000,
                message = "Quantidade maxima por item e 1000"
        )
        @Schema(
                description = "Quantidade de unidades solicitadas",
                example = "2",
                minimum = "1",
                maximum = "1000",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Integer quantidade

) {
}
