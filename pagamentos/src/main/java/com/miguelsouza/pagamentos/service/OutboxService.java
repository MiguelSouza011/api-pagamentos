package com.miguelsouza.pagamentos.service;

import com.miguelsouza.pagamentos.model.OutboxEvent;
import com.miguelsouza.pagamentos.model.Pagamento;
import com.miguelsouza.pagamentos.model.enums.StatusOutbox;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import com.miguelsouza.pagamentos.publisher.representation.PagamentoAprovadoEvent;
import com.miguelsouza.pagamentos.repository.OutboxEventRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class OutboxService {

    private static final String AGGREGATE_TYPE = "PAGAMENTO";

    private static final String EVENT_TYPE = "PAGAMENTO_APROVADO";

    private static final String TOPIC = "pagamentos-aprovados";

    private final OutboxEventRepository repository;

    private final ObjectMapper objectMapper;

    @Transactional(propagation = Propagation.MANDATORY)
    public void registrarPagamentoAprovado(Pagamento pagamento) {

        if (pagamento.getStatus() != StatusPagamento.APROVADO
                || pagamento.getAprovadoEm() == null) {

            throw new IllegalStateException(
                    "Pagamento precisa estar aprovado"
            );
        }

        if (repository.existsByAggregateIdAndEventType(
                pagamento.getId(),
                EVENT_TYPE
        )) {
            return;
        }

        UUID eventId = UUID.randomUUID();

        var evento = new PagamentoAprovadoEvent(

                eventId,
                1,
                pagamento.getId(),
                pagamento.getCodigoPedido(),
                pagamento.getCodigoCliente(),
                pagamento.getValor(),
                pagamento.getMoeda(),
                pagamento.getTipoPagamento().name(),
                pagamento.getProvedor(),
                pagamento.getAprovadoEm()

        );

        String payload = objectMapper.writeValueAsString(evento);

        Instant agora = Instant.now();

        var outbox = new OutboxEvent();

        outbox.setId(eventId);
        outbox.setAggregateId(pagamento.getId());
        outbox.setAggregateType(AGGREGATE_TYPE);
        outbox.setEventType(EVENT_TYPE);
        outbox.setTopic(TOPIC);
        outbox.setPayload(payload);
        outbox.setStatus(StatusOutbox.PENDENTE);
        outbox.setTentativas(0);
        outbox.setCriadoEm(agora);
        outbox.setProximaTentativaEm(agora);

        repository.save(outbox);

        log.info(
                "Evento {} registrado no outbox para pagamento {}",
                eventId,
                pagamento.getId()
        );
    }
}
