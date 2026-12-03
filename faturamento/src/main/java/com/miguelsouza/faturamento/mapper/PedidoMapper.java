package com.miguelsouza.faturamento.mapper;

import com.miguelsouza.faturamento.model.Cliente;
import com.miguelsouza.faturamento.model.ItemPedido;
import com.miguelsouza.faturamento.model.Pedido;
import com.miguelsouza.faturamento.subscriber.representation.DetalheItemPedidoDTO;
import com.miguelsouza.faturamento.subscriber.representation.DetalhePedidoDTO;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class PedidoMapper {

    public Pedido map(DetalhePedidoDTO representation) {
        Cliente cliente = new Cliente(
                representation.nome(),
                representation.cpf(),
                representation.numero(),
                representation.logradouro(),
                representation.bairro(),
                representation.email(),
                representation.telefone()
        );

        List<ItemPedido> itens = representation.itens().stream()
                .map(this::mapItem)
                .toList();

        return new Pedido(
                representation.codigo(),
                cliente,
                representation.dataPedido(),
                representation.total(),
                itens
        );
    }


    private ItemPedido mapItem(DetalheItemPedidoDTO representation) {
        return new ItemPedido(
                representation.codigoProduto(),
                representation.nome(),
                representation.valorUnitario(),
                representation.quantidade()
        );
    }
}
