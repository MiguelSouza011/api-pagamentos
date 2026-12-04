package com.miguelsouza.clientes.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Representacao dos dados cadastrais do cliente")
public record ClienteResponseDTO(

        @Schema(
                description = "Identificador do cliente",
                example = "1"
        )
        Long codigo,

        @Schema(
                description = "Nome completo",
                example = "Cliente Exemplo"
        )
        String nome,

        @Schema(
                description = "CPF cadastrado",
                example = "12345678909"
        )
        String cpf,

        @Schema(
                description = "Logradouro",
                example = "Rua Exemplo"
        )
        String logradouro,

        @Schema(
                description = "Numero do endereco",
                example = "100"
        )
        String numero,

        @Schema(
                description = "Bairro",
                example = "Centro"
        )
        String bairro,

        @Schema(
                description = "E-mail de contato",
                example = "cliente@example.com"
        )
        String email,

        @Schema(
                description = "Telefone de contato",
                example = "11999990000"
        )
        String telefone,

        @Schema(
                description = "Indica se o cliente esta ativo",
                example = "true"
        )
        boolean ativo
) {
}
