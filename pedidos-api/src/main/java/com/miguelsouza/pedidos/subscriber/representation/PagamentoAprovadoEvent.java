package com.miguelsouza.pedidos.subscriber.representation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record PagamentoAprovadoEvent(

        UUID eventId,

        Integer eventVersion,

        UUID pagamentoId,

        Long codigoPedido,

        Long codigoCliente,

        BigDecimal valor,

        String moeda,

        String tipoPagamento,

        String provedor,

        Instant aprovadoEm

) {
}
