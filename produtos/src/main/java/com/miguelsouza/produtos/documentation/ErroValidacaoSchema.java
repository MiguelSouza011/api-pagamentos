package com.miguelsouza.produtos.documentation;

import io.swagger.v3.oas.annotations.media.Schema;

import java.util.Map;

@Schema(description = "Resposta de erro de validacao")
public record ErroValidacaoSchema(

        @Schema(example = "about:blank")
        String type,

        @Schema(example = "Erro de validacao")
        String title,

        @Schema(example = "400")
        int status,

        @Schema(example = "Um ou mais campos possuem valores invalidos")
        String detail,

        @Schema(example = "/produtos")
        String instance,

        @Schema(description = "Mensagens de erro por campo")
        Map<String, String> errors

) {
}
