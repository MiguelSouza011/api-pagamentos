package com.miguelsouza.pagamentos.dtos;

import java.math.BigDecimal;

public record GatewayPagamentoRequest(

        BigDecimal amount,
        String currency,
        String reference,
        String method

) {
}
