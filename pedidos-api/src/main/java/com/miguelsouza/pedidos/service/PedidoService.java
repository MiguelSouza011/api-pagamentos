package com.miguelsouza.pedidos.service;

import com.miguelsouza.pedidos.client.ClientsClient;
import com.miguelsouza.pedidos.client.ProdutosClient;
import com.miguelsouza.pedidos.dto.PedidoPagamentoDTO;
import com.miguelsouza.pedidos.exception.ItemNaoEncontradoException;
import com.miguelsouza.pedidos.model.ItemPedido;
import com.miguelsouza.pedidos.model.Pedido;
import com.miguelsouza.pedidos.repository.ItemPedidoRepository;
import com.miguelsouza.pedidos.repository.PedidoRepository;
import com.miguelsouza.pedidos.security.ClienteAutenticadoService;
import com.miguelsouza.pedidos.validator.PedidoValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class PedidoService {

    private final PedidoRepository repository;
    private final ItemPedidoRepository itemPedidoRepository;
    private final PedidoValidator validator;
    private final ClientsClient apiClient;
    private final ProdutosClient apiProduto;
    private final ClienteAutenticadoService clienteAutenticadoService;

    @Transactional
    public Pedido save(Pedido pedido) {

        Long codigoCliente =
                clienteAutenticadoService.obterCodigoCliente();

        pedido.setCodigoCliente(codigoCliente);

        validator.validar(pedido);

        calcularTotal(pedido);

        repository.save(pedido);

        itemPedidoRepository.saveAll(pedido.getItens());

        log.info(
                "Pedido {} criado para cliente {}",
                pedido.getCodigo(),
                codigoCliente
        );

        return pedido;
    }

    private void calcularTotal(Pedido pedido) {

        BigDecimal total = pedido.getItens()
                .stream()
                .map(item -> item.getValorUnitario()
                        .multiply(
                                BigDecimal.valueOf(
                                        item.getQuantidade()
                                )
                        ))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        pedido.setTotal(total);
    }

    @Transactional(readOnly = true)
    public PedidoPagamentoDTO consultarParaPagamento(Long codigo) {

        Pedido pedido = buscarPedidoDoCliente(codigo)
                .orElseThrow(() ->
                        new ItemNaoEncontradoException(
                                "Pedido nao encontrado"
                        )
                );

        return new PedidoPagamentoDTO(
                pedido.getCodigo(),
                pedido.getCodigoCliente(),
                pedido.getTotal(),
                pedido.getStatus()
        );
    }

    @Transactional(readOnly = true)
    public Optional<Pedido> carregarDadosCompletosPedido(
            Long codigo
    ) {

        String authorization =
                clienteAutenticadoService.obterAuthorizationHeader();

        Optional<Pedido> pedido = buscarPedidoDoCliente(codigo);

        pedido.ifPresent(p -> {

            carregarDadosCliente(p, authorization);

            carregarItensPedidos(p, authorization);
        });

        return pedido;
    }

    private void carregarDadosCliente(
            Pedido pedido,
            String authorization
    ) {

        var response = apiClient.obterDados(
                pedido.getCodigoCliente(),
                authorization
        );

        var cliente = response.getBody();

        if (cliente == null) {

            throw new IllegalStateException(
                    "Servico de clientes retornou resposta vazia"
            );
        }

        pedido.setDadosCliente(cliente);
    }

    private void carregarItensPedidos(
            Pedido pedido,
            String authorization
    ) {

        List<ItemPedido> itens =
                itemPedidoRepository.findByPedido(pedido);

        pedido.setItens(itens);

        itens.forEach(
                item -> carregarDadosProduto(
                        item,
                        authorization
                )
        );
    }

    private void carregarDadosProduto(
            ItemPedido item,
            String authorization
    ) {

        var response = apiProduto.obterDados(
                item.getCodigoProduto(),
                authorization
        );

        var produto = response.getBody();

        if (produto == null) {

            throw new IllegalStateException(
                    "Servico de produtos retornou resposta vazia"
            );
        }

        item.setNomeProduto(produto.nome());
    }

    private Optional<Pedido> buscarPedidoDoCliente(Long codigo) {

        Long codigoCliente =
                clienteAutenticadoService.obterCodigoCliente();

        return repository.findByCodigoAndCodigoCliente(
                codigo,
                codigoCliente
        );
    }
}