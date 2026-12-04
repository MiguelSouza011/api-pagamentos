package com.miguelsouza.pagamentos.dtos;

import com.miguelsouza.pagamentos.model.enums.TipoPagamento;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

@Schema(
        name = "CriarPagamentoRequest",
        description = "Dados necessarios para iniciar um pagamento"
)
public record CriarPagamentoRequest(

        @NotNull(message = "O código do pedido é obrigatório")
        @Positive(message = "O código do pedido deve ser positivo")
        @Schema(
                description = "Identificador do pedido",
                example = "11",
                minimum = "1",
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        Long codigoPedido,

        @NotNull(message = "O tipo de pagamento é obrigatório")
        @Schema(
                description = "Metodo de pagamento utilizado",
                example = "PIX",
                allowableValues = {"PIX"},
                requiredMode = Schema.RequiredMode.REQUIRED
        )
        TipoPagamento tipoPagamento

) {
}
