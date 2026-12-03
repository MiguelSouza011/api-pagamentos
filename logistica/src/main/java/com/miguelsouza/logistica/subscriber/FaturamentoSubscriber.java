package com.miguelsouza.logistica.subscriber;

import com.miguelsouza.logistica.service.EnvioPedidoService;
import com.miguelsouza.logistica.subscriber.representation.AtualizacaoFaturamentoRepresentation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Component
@Slf4j
@RequiredArgsConstructor
public class FaturamentoSubscriber {

    private final ObjectMapper mapper;
    private final EnvioPedidoService service;

    @KafkaListener(groupId = "${spring.kafka.consumer.group-id}", topics = "${icompras.config.kafka.topics.pedidos-faturados}")
    public void listen(String json) {
        try {
            log.info("Recebendo pedido para envio: {}", json);

            var representation = mapper.readValue(json, AtualizacaoFaturamentoRepresentation.class);

            service.enviar(representation.codigo(), representation.urlNotaFiscal());

            log.info("Pedido processado com sucesso! Codigo {}", representation.codigo());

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

