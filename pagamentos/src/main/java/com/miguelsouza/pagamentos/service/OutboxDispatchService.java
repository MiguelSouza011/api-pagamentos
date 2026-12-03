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

        var eventoEncontrado = repository.buscarProximoEvento();

        if (eventoEncontrado.isEmpty()) {
            return false;
        }

        OutboxEvent evento = eventoEncontrado.get();

        evento.setTentativas(
                evento.getTentativas() + 1
        );

        try {

            kafkaTemplate.send(

                    evento.getTopic(),

                    evento.getAggregateId().toString(),

                    evento.getPayload()

            ).get(12, TimeUnit.SECONDS);

        } catch (InterruptedException exception) {

            Thread.currentThread().interrupt();

            registrarFalha(evento, exception);

            return false;

        } catch (Exception exception) {

            registrarFalha(evento, exception);

            return true;
        }

        evento.setStatus(StatusOutbox.PUBLICADO);
        evento.setPublicadoEm(Instant.now());
        evento.setUltimoErro(null);

        repository.save(evento);

        log.info(
                "Evento {} confirmado pelo Kafka. Topico: {}",
                evento.getId(),
                evento.getTopic()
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
