package com.miguelsouza.pagamentos.dtos;

import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import com.miguelsouza.pagamentos.model.enums.TipoPagamento;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PagamentoResponse(

        UUID id,
        Long codigoPedido,
        BigDecimal valor,
        String moeda,
        StatusPagamento status,
        TipoPagamento tipoPagamento,
        String provedor,
        String idExterno,
        String codigoPix,
        Instant criadoEm,
        Instant atualizadoEm,
        Instant aprovadoEm

) {
}
