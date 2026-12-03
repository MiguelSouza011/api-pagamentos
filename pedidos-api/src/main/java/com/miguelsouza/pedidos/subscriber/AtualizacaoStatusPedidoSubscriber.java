package com.miguelsouza.pedidos.subscriber;

import com.miguelsouza.pedidos.service.AtualizacaoStatusPedidoService;
import com.miguelsouza.pedidos.subscriber.representation.AtualizacaoStatusPedidoRepresentation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class AtualizacaoStatusPedidoSubscriber {

    private final AtualizacaoStatusPedidoService service;
    private final ObjectMapper mapper;

    @KafkaListener(groupId = "${spring.kafka.consumer.group-id}", topics = {
            "${miguelsouza.config.kafka.topics.pedidos-faturados}",
            "${miguelsouza.config.kafka.topics.pedidos-enviados}"
    })
    public void receberAtualizacao(String payload) {
        log.info("Recebendo atualização de status do pedido: {}", payload);

        try {
            var atualizacaoStatus = mapper.readValue(payload, AtualizacaoStatusPedidoRepresentation.class);
            service.atualizarStatus(atualizacaoStatus.codigo(), String.valueOf(atualizacaoStatus.status()), atualizacaoStatus.urlNotaFiscal(), atualizacaoStatus.codigoRastreio());
            log.info("Pedido atualizado com sucesso");

        } catch (JacksonException e) {
            log.error("Erro ao desserializar atualização recebida do Kafka. Payload: {}", payload, e);
            throw new IllegalArgumentException("Mensagem recebida do Kafka possui formato inválido", e);

        } catch (Exception e) {
            log.error("Falha ao atualizar status do pedido. Payload: {}", payload, e);
            throw new RuntimeException("Erro ao processar atualização de status do pedido", e);
        }
    }
}