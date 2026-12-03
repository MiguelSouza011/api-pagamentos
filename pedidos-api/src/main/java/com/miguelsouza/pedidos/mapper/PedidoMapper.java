package com.miguelsouza.pedidos.mapper;

import com.miguelsouza.pedidos.dto.ItemPedidoDTO;
import com.miguelsouza.pedidos.dto.NovoPedidoDTO;
import com.miguelsouza.pedidos.model.ItemPedido;
import com.miguelsouza.pedidos.model.Pedido;
import com.miguelsouza.pedidos.model.enums.StatusPedido;
import org.mapstruct.AfterMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

import java.time.LocalDateTime;

@Mapper(componentModel = "spring")
public interface PedidoMapper {

    @Mapping(target = "codigo", ignore = true)
    @Mapping(target = "total", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "dataPedido", ignore = true)
    @Mapping(target = "dadosCliente", ignore = true)
    @Mapping(target = "observacoes", ignore = true)
    @Mapping(target = "codigoRastreio", ignore = true)
    @Mapping(target = "urlNotaFiscal", ignore = true)
    @Mapping(target = "version", ignore = true)
    @Mapping(target = "codigoCliente", ignore = true)
    Pedido map(NovoPedidoDTO dto);

    @Mapping(target = "valorUnitario", ignore = true)
    @Mapping(target = "pedido", ignore = true)
    ItemPedido mapItem(ItemPedidoDTO dto);

    @AfterMapping
    default void afterMapping(@MappingTarget Pedido pedido) {

        pedido.setStatus(StatusPedido.REALIZADO);
        pedido.setDataPedido(LocalDateTime.now());

        pedido.getItens().forEach(
                item -> item.setPedido(pedido)
        );
    }
}