package com.miguelsouza.faturamento.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.math.BigDecimal;

@Getter
@AllArgsConstructor
public class ItemNotaDTO {

    private final Long codigo;
    private final String nome;
    private final Integer quantidade;
    private final BigDecimal valorUnitario;
    private final BigDecimal total;
}