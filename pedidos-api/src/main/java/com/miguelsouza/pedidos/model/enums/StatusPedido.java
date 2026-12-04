package com.miguelsouza.pedidos.model.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = """
        Estados do ciclo de vida do pedido:

        REALIZADO: pedido criado, aguardando pagamento.
        PAGO: pagamento confirmado.
        FATURADO: nota fiscal gerada.
        PREPARANDO_ENVIO: pedido em preparacao logistica.
        ENVIADO: pedido enviado.
        ERRO_PAGAMENTO: falha de pagamento registrada no pedido.
        """)
public enum StatusPedido {

    REALIZADO,
    PAGO,
    FATURADO,
    ENVIADO,
    ERRO_PAGAMENTO,
    PREPARANDO_ENVIO

}
