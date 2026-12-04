package com.miguelsouza.produtos.dto;

import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;

@Schema(
        name = "ProdutoResponseDTO",
        description = "Representacao de um produto cadastrado"
)
public record ProdutoResponseDTO(

        @Schema(
                description = "Identificador unico do produto",
                example = "1"
        )
        Long codigo,

        @Schema(
                description = "Nome comercial do produto",
                example = "Teclado Mecanico"
        )
        String nome,

        @Schema(
                description = "Valor unitario em reais",
                example = "150.00"
        )
        BigDecimal valorUnitario,

        @Schema(
                description = "Indica se o produto esta ativo no catalogo",
                example = "true"
        )
        boolean ativo

) {
}