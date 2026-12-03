package com.miguelsouza.pagamentos.dtos;

import com.miguelsouza.pagamentos.model.enums.TipoPagamento;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record CriarPagamentoRequest(

        @NotNull(message = "O código do pedido é obrigatório")
        @Positive(message = "O código do pedido deve ser positivo")
        Long codigoPedido,

        @NotNull(message = "O tipo de pagamento é obrigatório")
        TipoPagamento tipoPagamento

) {
}
