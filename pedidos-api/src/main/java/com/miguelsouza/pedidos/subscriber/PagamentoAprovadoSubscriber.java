package com.miguelsouza.pedidos.subscriber;

import com.miguelsouza.pedidos.exception.EventoInvalidoException;
import com.miguelsouza.pedidos.service.AtualizacaoStatusPagamentoService;
import com.miguelsouza.pedidos.subscriber.representation.PagamentoAprovadoEvent;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Component
@RequiredArgsConstructor
public class PagamentoAprovadoSubscriber {

    private final ObjectMapper objectMapper;

    private final AtualizacaoStatusPagamentoService service;

    @KafkaListener(

            topics = "pagamentos-aprovados",

            groupId = "icompras-confirmacao-pagamento",

            containerFactory = "pagamentoKafkaListenerFactory"
    )
    public void consumir(
            ConsumerRecord<String, String> record
    ) {

        log.info(
                "Evento recebido. Topico: {}, particao: {}, offset: {}",
                record.topic(),
                record.partition(),
                record.offset()
        );

        PagamentoAprovadoEvent evento;

        try {

            evento = objectMapper.readValue(
                    record.value(),
                    PagamentoAprovadoEvent.class
            );

        } catch (JacksonException | IllegalArgumentException e) {

            throw new EventoInvalidoException(
                    "Mensagem de pagamento possui JSON invalido",
                    e
            );
        }

        service.processarPagamentoAprovado(evento);
    }
}
