package com.miguelsouza.faturamento.mapper;

import com.miguelsouza.faturamento.dto.ItemNotaDTO;
import com.miguelsouza.faturamento.model.ItemPedido;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ItemNotaMapper {

    public ItemNotaDTO toDto(ItemPedido item) {   // use o tipo real de pedido.itens()
        return new ItemNotaDTO(
                item.codigo(),
                item.descricao(),
                item.quantidade(),
                item.valorUnitario(),
                item.getValorTotal());
    }

    public List<ItemNotaDTO> toDto(List<ItemPedido> itens) {
        return itens.stream().map(this::toDto).toList();
    }
}
