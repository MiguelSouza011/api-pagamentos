package com.miguelsouza.produtos.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

@Schema(
        name = "ProdutoDTO",
        description = "Dados para cadastro e atualizacao de produtos"
)
public record ProdutoDTO(

        @NotBlank(message = "Nome é obrigatório")
        @Size(
                max = 100,
                message = "Nome deve ter no máximo 100 caracteres"
        )
        @Schema(
                description = "Nome comercial do produto",
                example = "Teclado Mecanico",
                minLength = 1,
                maxLength = 100,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String nome,

        @NotNull(message = "Valor unitário é obrigatório")
        @DecimalMin(
                value = "0.01",
                message = "Valor unitário deve ser maior que zero"
        )
        @Digits(
                integer = 14,
                fraction = 2,
                message = "Valor deve possuir até 14 dígitos inteiros e 2 decimais"
        )
        @Schema(
                description = "Preco unitario do produto em reais",
                example = "150.00",
                minimum = "0.01",
                maximum = "99999999999999.99",
                multipleOf = 0.01,
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        BigDecimal valorUnitario

) {
}
