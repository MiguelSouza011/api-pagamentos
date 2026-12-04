package com.miguelsouza.pedidos.dto;

import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

@Schema(
        name = "NovoPedidoDTO",
        description = "Dados necessarios para criacao de um pedido"
)
public record NovoPedidoDTO(

        @NotEmpty(message = "O pedido deve possuir pelo menos um item")
        @Size(
                max = 100,
                message = "O pedido deve possuir no maximo 100 itens"
        )
        @ArraySchema(
                minItems = 1,
                maxItems = 100,
                arraySchema = @Schema(
                        description = "Itens que compoem o pedido",
                        requiredMode = Schema.RequiredMode.REQUIRED
                ),
                schema = @Schema(
                        implementation = ItemPedidoDTO.class
                )
        )
        List<@NotNull @Valid ItemPedidoDTO> itens

) {
}