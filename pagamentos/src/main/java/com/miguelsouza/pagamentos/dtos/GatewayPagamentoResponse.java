package com.miguelsouza.pagamentos.dtos;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.time.Instant;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GatewayPagamentoResponse(

        String id,
        String type,
        String status,
        BigDecimal amount,
        String currency,
        String reference,
        String method,
        String environment,
        Boolean simulated,

        @JsonProperty("created_at")
        Instant createdAt,

        @JsonProperty("pix_code")
        String pixCode

) {
}
