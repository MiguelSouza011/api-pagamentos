package com.miguelsouza.produtos.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProdutoDTO(
        @NotBlank(message = "Nome é obrigatório")
        String nome,
        @NotBlank(message = "Valor unitário é obrigatório")
        @Size(max = 100, message = "Valor unitário deve ter no máximo 100 caracteres")
        BigDecimal valorUnitario
) {
}
