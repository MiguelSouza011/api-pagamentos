package com.miguelsouza.pedidos.publisher.representation;

import com.miguelsouza.pedidos.model.enums.StatusPedido;

import java.math.BigDecimal;
import java.util.List;

public record DetalhePedidoDTO(
        Long codigo,
        Long codigoCliente,
        String nome,
        String cpf,
        String logradouro,
        String numero,
        String bairro,
        String email,
        String telefone,
        String dataPedido,
        BigDecimal total,
        StatusPedido status,
        String urlNotaFiscal,
        String codigoRastreio,
        List<DetalheItemPedidoDTO> itens
) {
}
