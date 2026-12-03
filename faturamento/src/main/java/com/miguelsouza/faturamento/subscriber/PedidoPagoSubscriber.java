package com.miguelsouza.faturamento.subscriber;

import com.miguelsouza.faturamento.mapper.PedidoMapper;
import com.miguelsouza.faturamento.model.Pedido;
import com.miguelsouza.faturamento.service.GeradorNotaFiscalService;
import com.miguelsouza.faturamento.subscriber.representation.DetalhePedidoDTO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
@Slf4j
@RequiredArgsConstructor
public class PedidoPagoSubscriber {

    private final ObjectMapper mapper;
    private final GeradorNotaFiscalService service;
    private final PedidoMapper pedidoMapper;

    @KafkaListener(groupId = "icompras-faturamento", topics = "${icompras.config.kafka.topics.pedidos-pagos}")
    public void listen(String json) {
        try {
            log.info("Recebendo pedido para faturamento: {}", json);
            var representation = mapper.readValue(json, DetalhePedidoDTO.class);
            Pedido pedido = pedidoMapper.map(representation);
            service.gerar(pedido);
        } catch (JacksonException e) {
            log.error(
                    "Erro ao converter mensagem JSON recebida do Kafka. Conteúdo: {}",
                    json, e);
            throw new IllegalArgumentException(
                    "Mensagem de pedido pago possui formato inválido", e
            );
        } catch (Exception e) {
            log.error("Falha ao gerar faturamento para o pedido. Erro: {}", e.getMessage(), e);
            throw e;
        }
    }

}
