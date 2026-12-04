package com.miguelsouza.pagamentos.dtos;

import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import com.miguelsouza.pagamentos.model.enums.TipoPagamento;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Schema(
        name = "PagamentoResponse",
        description = "Representacao de uma transacao financeira"
)
public record PagamentoResponse(

        @Schema(
                description = "Identificador interno do pagamento",
                format = "uuid",
                example = "b9a0849c-9825-4520-bb52-2a7049fff390"
        )
        UUID id,

        @Schema(
                description = "Identificador do pedido associado",
                example = "11"
        )
        Long codigoPedido,

        @Schema(
                description = "Valor obtido diretamente do pedido",
                example = "150.00"
        )
        BigDecimal valor,

        @Schema(
                description = "Codigo da moeda",
                example = "BRL"
        )
        String moeda,

        @Schema(
                description = "Estado atual da transacao",
                example = "PENDENTE"
        )
        StatusPagamento status,

        @Schema(
                description = "Metodo de pagamento",
                example = "PIX"
        )
        TipoPagamento tipoPagamento,

        @Schema(
                description = "Provedor externo de pagamentos",
                example = "JUNTOS_SE_FAZ"
        )
        String provedor,

        @Schema(
                description = "Identificador retornado pelo provedor",
                example = "payments_e1e75aca056ddcdc",
                nullable = true
        )
        String idExterno,

        @Schema(
                description = "Codigo PIX simulado, sem valor financeiro",
                example = "SIMULATED_PIX_NOT_PAYABLE_payments_e1e75aca056ddcdc",
                nullable = true
        )
        String codigoPix,

        @Schema(
                description = "Data de criacao em UTC",
                example = "2026-12-04T14:00:00Z"
        )
        Instant criadoEm,

        @Schema(
                description = "Data da ultima atualizacao em UTC",
                example = "2026-12-04T14:00:01Z"
        )
        Instant atualizadoEm,

        @Schema(
                description = "Data de aprovacao em UTC, quando aplicavel",
                example = "2026-12-04T14:05:00Z",
                nullable = true
        )
        Instant aprovadoEm

) {}
