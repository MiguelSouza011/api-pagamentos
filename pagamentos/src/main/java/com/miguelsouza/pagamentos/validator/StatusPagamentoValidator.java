package com.miguelsouza.pagamentos.validator;

import com.miguelsouza.pagamentos.exception.ConflitoException;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Set;

@Component
public class StatusPagamentoValidator {

    private static final Map<StatusPagamento, Set<StatusPagamento>>
            TRANSICOES_PERMITIDAS = Map.of(

            StatusPagamento.CRIADO, Set.of(
                    StatusPagamento.PROCESSANDO
            ),

            StatusPagamento.PROCESSANDO, Set.of(
                    StatusPagamento.PENDENTE,
                    StatusPagamento.APROVADO,
                    StatusPagamento.RECUSADO,
                    StatusPagamento.CANCELADO,
                    StatusPagamento.ERRO_INTEGRACAO,
                    StatusPagamento.INDETERMINADO
            ),

            StatusPagamento.PENDENTE, Set.of(
                    StatusPagamento.PROCESSANDO
            )
    );

    public void validarTransicao(
            StatusPagamento atual,
            StatusPagamento novo
    ) {

        if (atual == novo) {
            return;
        }

        var permitidos = TRANSICOES_PERMITIDAS
                .getOrDefault(atual, Set.of());

        if (!permitidos.contains(novo)) {

            throw new ConflitoException(
                    "Transicao de pagamento invalida: "
                            + atual + " -> " + novo
            );
        }
    }
}
