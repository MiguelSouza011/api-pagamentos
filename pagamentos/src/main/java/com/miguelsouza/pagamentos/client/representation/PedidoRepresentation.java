package com.miguelsouza.pagamentos.client.representation;

import java.math.BigDecimal;

public record PedidoRepresentation(

        Long codigoPedido,
        Long codigoCliente,
        BigDecimal total,
        String status

) {
}
