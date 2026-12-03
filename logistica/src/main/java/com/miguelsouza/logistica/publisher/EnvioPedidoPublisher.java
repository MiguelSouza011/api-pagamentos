package com.miguelsouza.logistica.publisher;

import com.miguelsouza.logistica.model.AtualizacaoEnvioPedido;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@RequiredArgsConstructor
@Component
public class EnvioPedidoPublisher {

    private final ObjectMapper mapper;
    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${icompras.config.kafka.topics.pedidos-enviados}")
    private String topico;

    public void enviar(AtualizacaoEnvioPedido atualizacaoEnvioPedido) {
        log.info("Publicando pedido enviado {}", atualizacaoEnvioPedido.codigo());

        try {
            var json = mapper.writeValueAsString(atualizacaoEnvioPedido);

            kafkaTemplate.send(topico, "dados", json);
            log.info("Publicado pedido enviado {}, codigo rastreio {}", atualizacaoEnvioPedido.codigo(), atualizacaoEnvioPedido.codigoRastreio());
        } catch (Exception e) {
            log.error("Erro ao publicar mensagem no Kafka. Pedido: {}", atualizacaoEnvioPedido.codigo(), e);
            throw new RuntimeException("Falha ao publicar envio do pedido: " + atualizacaoEnvioPedido.codigo(), e);
        }
    }
}
