package com.miguelsouza.pedidos.service;

import com.miguelsouza.pedidos.model.enums.StatusPedido;
import com.miguelsouza.pedidos.repository.PedidoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AtualizacaoStatusPedidoService {

    private final PedidoRepository repository;

    @Transactional
    public void atualizarStatus(Long codigo, String status, String urlNotaFiscal, String codigoRastreio) {

        repository.findById(codigo).ifPresent(pedido -> {
            pedido.setStatus(StatusPedido.valueOf(status));

            if(urlNotaFiscal != null) {
                pedido.setUrlNotaFiscal(urlNotaFiscal);
            }

            if(codigoRastreio != null) {
                pedido.setCodigoRastreio(codigoRastreio);
            }
            repository.save(pedido);
        });
    }
}
