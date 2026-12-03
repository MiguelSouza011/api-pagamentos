package com.miguelsouza.pagamentos.validator;

import com.miguelsouza.pagamentos.client.representation.PedidoRepresentation;
import com.miguelsouza.pagamentos.exception.ConflitoException;
import com.miguelsouza.pagamentos.exception.IntegracaoException;
import com.miguelsouza.pagamentos.exception.RecursoNaoEncontradoException;
import org.springframework.stereotype.Component;

import java.util.Objects;

@Component
public class PagamentoValidator {

    public void validarPedido(
            PedidoRepresentation pedido,
            Long codigoCliente
    ) {

        if (pedido == null ||
                !Objects.equals(pedido.codigoCliente(), codigoCliente)) {

            throw new RecursoNaoEncontradoException(
                    "Pedido não encontrado"
            );
        }

        if (!"REALIZADO".equals(pedido.status())
                && !"ERRO_PAGAMENTO".equals(pedido.status())) {

            throw new ConflitoException(
                    "O pedido não está disponível para pagamento"
            );
        }

        if (pedido.total() == null ||
                pedido.total().signum() <= 0) {

            throw new IntegracaoException(
                    "Pedido com valor inválido"
            );
        }
    }
}
