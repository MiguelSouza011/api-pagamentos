package com.miguelsouza.faturamento.publisher;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.miguelsouza.faturamento.exceptions.FaturamentoPublicationException;
import com.miguelsouza.faturamento.model.Pedido;
import com.miguelsouza.faturamento.publisher.representation.AtualizacaoStatusPedido;
import com.miguelsouza.faturamento.publisher.representation.StatusPedido;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Slf4j
@RequiredArgsConstructor
@Component
public class FaturamentoPublisher {

    private final KafkaTemplate<String, String> template;
    private final ObjectMapper mapper;

    @Value("${icompras.config.kafka.topics.pedidos-faturados}")
    private String topico;

    public void publicar(Pedido pedido, String urlNotaFiscal) {
        try {
            var representation = new AtualizacaoStatusPedido(
                    pedido.codigo(),
                    StatusPedido.FATURADO,
                    urlNotaFiscal
            );
            String json = mapper.writeValueAsString(representation);
            template.send(topico, "dados", json);

        } catch (JsonProcessingException e) {
            log.error("Erro ao serializar atualização de faturamento. Pedido: {}",
                    pedido.codigo(), e);
            throw new FaturamentoPublicationException(
                    "Não foi possível serializar a atualização do pedido: "
                            + pedido.codigo(), e
            );

        } catch (KafkaException e) {
            log.error("Erro ao publicar mensagem no Kafka. Pedido: {}",
                    pedido.codigo(), e);
            throw new FaturamentoPublicationException(
                    "Falha ao publicar faturamento do pedido: "
                            + pedido.codigo(), e
            );
        }
    }
}
