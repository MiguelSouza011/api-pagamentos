package com.miguelsouza.pagamentos.model.enums;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = """
        Estados possiveis de uma transacao:

        CRIADO: transacao registrada inicialmente.
        PROCESSANDO: operacao em processamento.
        PENDENTE: aguardando confirmacao.
        APROVADO: pagamento confirmado.
        RECUSADO: pagamento recusado.
        CANCELADO: pagamento cancelado.
        ERRO_INTEGRACAO: falha de integracao registrada.
        INDETERMINADO: resultado externo nao confirmado.
        """)
public enum StatusPagamento {

    CRIADO,
    PROCESSANDO,
    PENDENTE,
    APROVADO,
    RECUSADO,
    CANCELADO,
    ERRO_INTEGRACAO,
    INDETERMINADO

}
