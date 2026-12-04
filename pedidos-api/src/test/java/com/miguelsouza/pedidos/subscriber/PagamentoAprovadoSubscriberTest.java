package com.miguelsouza.pedidos.subscriber;

import com.miguelsouza.pedidos.exception.EventoInvalidoException;
import com.miguelsouza.pedidos.service.AtualizacaoStatusPagamentoService;
import com.miguelsouza.pedidos.subscriber.representation.PagamentoAprovadoEvent;

import org.apache.kafka.clients.consumer.ConsumerRecord;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Consumo de eventos de pagamento")
class PagamentoAprovadoSubscriberTest {

    @Mock
    private AtualizacaoStatusPagamentoService service;

    private PagamentoAprovadoSubscriber subscriber;

    private ObjectMapper objectMapper;

    private static final String TOPICO =
            "pagamentos-aprovados";

    private static final UUID EVENTO_ID =
            UUID.fromString(
                    "550e8400-e29b-41d4-a716-446655440000"
            );

    private static final UUID PAGAMENTO_ID =
            UUID.fromString(
                    "550e8400-e29b-41d4-a716-446655440001"
            );

    private static final String JSON_VALIDO = """
            {
                "eventId": "550e8400-e29b-41d4-a716-446655440000",
                "eventVersion": 1,
                "pagamentoId": "550e8400-e29b-41d4-a716-446655440001",
                "codigoPedido": 11,
                "codigoCliente": 7,
                "valor": 150.00,
                "moeda": "BRL",
                "tipoPagamento": "PIX",
                "provedor": "JUNTOS_SE_FAZ",
                "aprovadoEm": "2026-12-04T12:00:00Z"
            }
            """;

    @BeforeEach
    void configurar() {

        objectMapper = new ObjectMapper();

        subscriber = new PagamentoAprovadoSubscriber(
                objectMapper,
                service
        );
    }

    // ==========================================
    // MENSAGEM VALIDA
    // ==========================================

    @Test
    @DisplayName("Deve desserializar e processar evento valido")
    void deveProcessarEventoValido() {

        subscriber.consumir(
                criarRecord(JSON_VALIDO)
        );

        var captor = ArgumentCaptor.forClass(
                PagamentoAprovadoEvent.class
        );

        verify(service)
                .processarPagamentoAprovado(
                        captor.capture()
                );

        var evento = captor.getValue();

        assertThat(evento.eventId())
                .isEqualTo(EVENTO_ID);

        assertThat(evento.eventVersion())
                .isEqualTo(1);

        assertThat(evento.pagamentoId())
                .isEqualTo(PAGAMENTO_ID);

        assertThat(evento.codigoPedido())
                .isEqualTo(11L);

        assertThat(evento.codigoCliente())
                .isEqualTo(7L);

        assertThat(evento.valor())
                .isEqualByComparingTo(
                        new BigDecimal("150.00")
                );

        assertThat(evento.moeda())
                .isEqualTo("BRL");

        assertThat(evento.tipoPagamento())
                .isEqualTo("PIX");

        assertThat(evento.provedor())
                .isEqualTo("JUNTOS_SE_FAZ");

        assertThat(evento.aprovadoEm())
                .isEqualTo(
                        Instant.parse(
                                "2026-12-04T12:00:00Z"
                        )
                );
    }

    // ==========================================
    // JSON INVALIDO
    // ==========================================

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ",
            "{",
            "mensagem-invalida",
            "{invalid-json}",
            "{\"eventId\":\"uuid-invalido\"}"
    })
    @DisplayName("Deve rejeitar mensagens invalidas")
    void deveRejeitarMensagemInvalida(
            String payload
    ) {

        assertThatThrownBy(() ->
                subscriber.consumir(
                        criarRecord(payload)
                )
        ).isInstanceOf(EventoInvalidoException.class)
                .hasMessageContaining("JSON invalido");

        verifyNoInteractions(service);
    }

    // ==========================================
    // EVENTO INCOMPLETO
    // ==========================================

    @Test
    @DisplayName("Deve delegar validacao de negocio ao service")
    void deveDelegarValidacaoDeNegocio() {

        subscriber.consumir(
                criarRecord("{}")
        );

        var captor = ArgumentCaptor.forClass(
                PagamentoAprovadoEvent.class
        );

        verify(service)
                .processarPagamentoAprovado(
                        captor.capture()
                );

        assertThat(captor.getValue().eventId())
                .isNull();
    }

    // ==========================================
    // PROPAGACAO DE ERROS
    // ==========================================

    @Test
    @DisplayName("Deve propagar erro de negocio para tratamento Kafka")
    void devePropagarErroDeNegocio() {

        doThrow(
                new EventoInvalidoException(
                        "Valor financeiro divergente"
                )
        ).when(service)
                .processarPagamentoAprovado(
                        any(PagamentoAprovadoEvent.class)
                );

        assertThatThrownBy(() ->
                subscriber.consumir(
                        criarRecord(JSON_VALIDO)
                )
        ).isInstanceOf(EventoInvalidoException.class)
                .hasMessage("Valor financeiro divergente");
    }

    @Test
    @DisplayName("Deve propagar falha temporaria para retry")
    void devePropagarFalhaTemporaria() {

        doThrow(
                new IllegalStateException(
                        "Banco indisponivel"
                )
        ).when(service)
                .processarPagamentoAprovado(
                        any(PagamentoAprovadoEvent.class)
                );

        assertThatThrownBy(() ->
                subscriber.consumir(
                        criarRecord(JSON_VALIDO)
                )
        ).isInstanceOf(IllegalStateException.class)
                .hasMessage("Banco indisponivel");
    }

    // ==========================================
    // FACTORY METHOD
    // ==========================================

    private ConsumerRecord<String, String> criarRecord(
            String payload
    ) {

        return new ConsumerRecord<>(
                TOPICO,
                0,
                100L,
                PAGAMENTO_ID.toString(),
                payload
        );
    }
}
