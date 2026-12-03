package com.miguelsouza.pedidos.validator;

import com.miguelsouza.pedidos.client.ClientsClient;
import com.miguelsouza.pedidos.client.ProdutosClient;
import com.miguelsouza.pedidos.exception.ValidationException;
import com.miguelsouza.pedidos.model.ItemPedido;
import com.miguelsouza.pedidos.model.Pedido;
import com.miguelsouza.pedidos.security.ClienteAutenticadoService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class PedidoValidator {

    private final ProdutosClient produtosClient;
    private final ClientsClient clientsClient;
    private final ClienteAutenticadoService clienteAutenticadoService;

    public void validar(Pedido pedido) {

        String authorization =
                clienteAutenticadoService.obterAuthorizationHeader();

        validarCliente(
                pedido.getCodigoCliente(),
                authorization
        );

        pedido.getItens().forEach(
                item -> validarItem(item, authorization)
        );
    }

    private void validarCliente(
            Long codigoCliente,
            String authorization
    ) {

        try {

            var cliente = clientsClient
                    .obterDados(codigoCliente, authorization)
                    .getBody();

            if (cliente == null || !cliente.ativo()) {

                throw new ValidationException(
                        "codigoCliente",
                        "Cliente inválido ou inativo"
                );
            }

        } catch (FeignException.NotFound e) {

            throw new ValidationException(
                    "codigoCliente",
                    "Cliente não encontrado"
            );
        }
    }

    private void validarItem(
            ItemPedido item,
            String authorization
    ) {

        try {

            var produto = produtosClient
                    .obterDados(
                            item.getCodigoProduto(),
                            authorization
                    )
                    .getBody();

            if (produto == null || !produto.ativo()) {

                throw new ValidationException(
                        "codigoProduto",
                        "Produto inválido ou inativo"
                );
            }

            var preco = produto.valorUnitario();

            if (preco == null || preco.signum() <= 0) {

                throw new ValidationException(
                        "codigoProduto",
                        "Produto com preço inválido"
                );
            }

            item.setValorUnitario(preco);
            item.setNomeProduto(produto.nome());

        } catch (FeignException.NotFound e) {

            throw new ValidationException(
                    "codigoProduto",
                    "Produto não encontrado"
            );
        }
    }
}