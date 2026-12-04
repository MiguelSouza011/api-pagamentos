package com.miguelsouza.clientes.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.br.CPF;

@Schema(description = "Dados para cadastro e atualizacao de clientes")
public record ClienteRequestDTO(

        @NotBlank(message = "Nome é obrigatório")
        @Size(max = 150)
        @Schema(
                description = "Nome completo do cliente",
                example = "Cliente Exemplo",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String nome,

        @NotBlank(message = "CPF é obrigatório")
        @CPF(message = "CPF inválido")
        @Schema(
                description = "CPF valido e unico",
                example = "12345678909",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        String cpf,

        @Size(max = 100)
        @Schema(
                description = "Logradouro do endereco",
                example = "Rua Exemplo"
        )
        String logradouro,

        @Size(max = 10)
        @Schema(
                description = "Numero do endereco",
                example = "100"
        )
        String numero,

        @Size(max = 100)
        @Schema(
                description = "Bairro",
                example = "Centro"
        )
        String bairro,

        @Email(message = "E-mail inválido")
        @Size(max = 150)
        @Schema(
                description = "E-mail de contato",
                example = "cliente@example.com"
        )
        String email,

        @Size(max = 20)
        @Schema(
                description = "Telefone de contato",
                example = "11999990000"
        )
        String telefone
) {
}