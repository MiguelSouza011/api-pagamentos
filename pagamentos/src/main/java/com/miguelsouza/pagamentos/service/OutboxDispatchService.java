package com.miguelsouza.pagamentos.service;

import com.miguelsouza.pagamentos.model.OutboxEvent;
import com.miguelsouza.pagamentos.model.enums.StatusOutbox;
import com.miguelsouza.pagamentos.repository.OutboxEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxDispatchService {

    private final OutboxEventRepository repository;

    private final KafkaTemplate<String, String> kafkaTemplate;

    @Value("${outbox.max-attempts:10}")
    private int maxAttempts;

    @Transactional
    public boolean publicarProximoEvento() {

        log.info("Iniciando consulta de eventos pendentes");

        var eventoEncontrado = repository.buscarProximoEvento();

        if (eventoEncontrado.isEmpty()) {

            log.info("Nenhum evento elegivel encontrado");

            return false;
        }

        OutboxEvent evento = eventoEncontrado.get();

        log.info(
                "Evento encontrado: {} | Topico: {} | Tentativas: {}",
                evento.getId(),
                evento.getTopic(),
                evento.getTentativas()
        );

        evento.setTentativas(
                evento.getTentativas() + 1
        );

        try {

            log.info(
                    "Enviando evento {} para o Kafka",
                    evento.getId()
            );

            var resultado = kafkaTemplate.send(

                    evento.getTopic(),

                    evento.getAggregateId().toString(),

                    evento.getPayload()

            ).get(12, TimeUnit.SECONDS);

            log.info(
                    "Kafka confirmou evento {} | Particao: {} | Offset: {}",
                    evento.getId(),
                    resultado.getRecordMetadata().partition(),
                    resultado.getRecordMetadata().offset()
            );

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            log.error("Publicacao interrompida", exception);

            registrarFalha(evento, exception);

            return false;

        } catch (Exception exception) {

            log.error(
                    "Erro ao publicar evento {}",
                    evento.getId(),
                    exception
            );

            registrarFalha(evento, exception);

            return true;
        }

        evento.setStatus(StatusOutbox.PUBLICADO);
        evento.setPublicadoEm(Instant.now());
        evento.setUltimoErro(null);

        repository.saveAndFlush(evento);

        log.info(
                "Evento {} atualizado para PUBLICADO. Aguardando commit",
                evento.getId()
        );

        return true;
    }

    private void registrarFalha(
            OutboxEvent evento,
            Exception exception
    ) {

        evento.setUltimoErro(
                exception.getClass().getSimpleName()
        );

        if (evento.getTentativas() >= maxAttempts) {

            evento.setStatus(StatusOutbox.FALHA);

            log.error(
                    "Evento {} atingiu o limite de tentativas",
                    evento.getId()
            );

        } else {

            long atraso = calcularBackoff(
                    evento.getTentativas()
            );

            evento.setStatus(StatusOutbox.PENDENTE);

            evento.setProximaTentativaEm(
                    Instant.now().plusSeconds(atraso)
            );

            log.warn(
                    "Falha ao publicar evento {}. Tentativa {}. "
                            + "Nova tentativa em {} segundos",
                    evento.getId(),
                    evento.getTentativas(),
                    atraso
            );
        }

        repository.save(evento);
    }

    private long calcularBackoff(int tentativas) {

        int expoente = Math.min(
                Math.max(tentativas - 1, 0),
                8
        );

        return Math.min(
                5L * (1L << expoente),
                300L
        );
    }
}
