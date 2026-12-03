package com.miguelsouza.pedidos.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;

public record ItemPedidoDTO(

        @NotNull
        @Positive
        Long codigoProduto,

        @NotNull
        @Positive
        @Max(1000)
        Integer quantidade

) {
}
