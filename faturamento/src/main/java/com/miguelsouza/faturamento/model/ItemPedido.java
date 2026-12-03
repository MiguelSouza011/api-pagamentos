package com.miguelsouza.faturamento.model;

import java.math.BigDecimal;

public record ItemPedido(
        Long codigo,
        String descricao,
        BigDecimal valorUnitario,
        Integer quantidade
) {
    public BigDecimal getValorTotal() {
        return BigDecimal.valueOf(this.quantidade).multiply(this.valorUnitario);
    }
}
