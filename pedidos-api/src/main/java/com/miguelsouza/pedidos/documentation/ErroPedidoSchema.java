package com.miguelsouza.pedidos.documentation;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

@Schema(description = "Representacao dos erros HTTP de pedidos")
public record ErroPedidoSchema(

        @Schema(
                description = "Identificador do tipo de problema",
                example = "urn:problem:validacao"
        )
        String type,

        @Schema(example = "Dados inválidos")
        String title,

        @Schema(example = "400")
        Integer status,

        @Schema(example = "Um ou mais campos são inválidos")
        String detail,

        @Schema(example = "/pedidos")
        String instance,

        @Schema(
                description = "Campo associado a uma falha de negocio",
                nullable = true
        )
        String field,

        @Schema(
                description = "Erros de validacao por campo, quando aplicavel",
                nullable = true
        )
        Map<String, String> errors

) {
}