package com.miguelsouza.pagamentos.service;

import com.miguelsouza.pagamentos.model.OutboxEvent;
import com.miguelsouza.pagamentos.model.enums.StatusOutbox;
import com.miguelsouza.pagamentos.repository.OutboxEventRepository;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.clients.producer.RecordMetadata;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Publicacao confiavel de eventos Outbox")
class OutboxDispatchServiceTest {

    @Mock
    private OutboxEventRepository repository;

    @Mock
    private KafkaTemplate<String, String> kafkaTemplate;

    @Mock
    private CompletableFuture<SendResult<String, String>> future;

    @InjectMocks
    private OutboxDispatchService service;

    private static final UUID EVENTO_ID =
            UUID.fromString(
                    "550e8400-e29b-41d4-a716-446655440000"
            );

    private static final UUID PAGAMENTO_ID =
            UUID.fromString(
                    "550e8400-e29b-41d4-a716-446655440001"
            );

    private static final String TOPICO =
            "pagamentos-aprovados";

    private static final String PAYLOAD = """
            {
                "eventVersion": 1,
                "codigoPedido": 11,
                "codigoCliente": 7,
                "valor": 150.00,
                "moeda": "BRL"
            }
            """;

    @BeforeEach
    void configurar() {

        ReflectionTestUtils.setField(
                service,
                "maxAttempts",
                10
        );
    }

    // ==========================================
    // AUSENCIA DE EVENTOS
    // ==========================================

    @Test
    @DisplayName("Nao deve publicar quando nao existem eventos")
    void naoDevePublicarSemEventos() {

        when(repository.buscarProximoEvento())
                .thenReturn(Optional.empty());

        boolean resultado =
                service.publicarProximoEvento();

        assertThat(resultado).isFalse();

        verify(repository).buscarProximoEvento();

        verifyNoInteractions(kafkaTemplate);

        verify(repository, never())
                .save(any(OutboxEvent.class));

        verify(repository, never())
                .saveAndFlush(any(OutboxEvent.class));
    }

    // ==========================================
    // PUBLICACAO COM SUCESSO
    // ==========================================

    @Test
    @DisplayName("Deve publicar evento e registrar confirmacao")
    void devePublicarEventoComSucesso() {

        var evento = criarEvento(0);

        evento.setUltimoErro("Erro anterior");

        when(repository.buscarProximoEvento())
                .thenReturn(Optional.of(evento));

        when(kafkaTemplate.send(
                TOPICO,
                PAGAMENTO_ID.toString(),
                PAYLOAD
        )).thenReturn(
                CompletableFuture.completedFuture(
                        criarSendResult()
                )
        );

        boolean resultado =
                service.publicarProximoEvento();

        assertThat(resultado).isTrue();

        assertThat(evento.getStatus())
                .isEqualTo(StatusOutbox.PUBLICADO);

        assertThat(evento.getTentativas())
                .isEqualTo(1);

        assertThat(evento.getPublicadoEm())
                .isNotNull();

        assertThat(evento.getUltimoErro())
                .isNull();

        verify(kafkaTemplate).send(
                TOPICO,
                PAGAMENTO_ID.toString(),
                PAYLOAD
        );

        verify(repository).saveAndFlush(evento);

        verify(repository, never())
                .save(any(OutboxEvent.class));
    }

    // ==========================================
    // ORDEM DAS OPERACOES
    // ==========================================

    @Test
    @DisplayName("Deve confirmar Kafka antes de persistir PUBLICADO")
    void deveRespeitarOrdemDaPublicacao()
            throws Exception {

        var evento = criarEvento(0);

        when(repository.buscarProximoEvento())
                .thenReturn(Optional.of(evento));

        when(kafkaTemplate.send(
                TOPICO,
                PAGAMENTO_ID.toString(),
                PAYLOAD
        )).thenReturn(future);

        when(future.get(12, TimeUnit.SECONDS))
                .thenReturn(criarSendResult());

        service.publicarProximoEvento();

        var ordem = inOrder(
                repository,
                kafkaTemplate,
                future
        );

        ordem.verify(repository)
                .buscarProximoEvento();

        ordem.verify(kafkaTemplate)
                .send(
                        TOPICO,
                        PAGAMENTO_ID.toString(),
                        PAYLOAD
                );

        ordem.verify(future)
                .get(12, TimeUnit.SECONDS);

        ordem.verify(repository)
                .saveAndFlush(evento);

        assertThat(evento.getStatus())
                .isEqualTo(StatusOutbox.PUBLICADO);
    }

    // ==========================================
    // KAFKA INDISPONIVEL
    // ==========================================

    @Test
    @DisplayName("Deve reagendar evento quando Kafka falhar")
    void deveReagendarEventoQuandoKafkaFalhar() {

        var evento = criarEvento(0);

        when(repository.buscarProximoEvento())
                .thenReturn(Optional.of(evento));

        when(kafkaTemplate.send(
                TOPICO,
                PAGAMENTO_ID.toString(),
                PAYLOAD
        )).thenReturn(
                CompletableFuture.failedFuture(
                        new IllegalStateException(
                                "Kafka indisponivel"
                        )
                )
        );

        Instant antes = Instant.now();

        boolean resultado =
                service.publicarProximoEvento();

        Instant depois = Instant.now();

        assertThat(resultado).isTrue();

        assertThat(evento.getStatus())
                .isEqualTo(StatusOutbox.PENDENTE);

        assertThat(evento.getTentativas())
                .isEqualTo(1);

        assertThat(evento.getPublicadoEm())
                .isNull();

        assertThat(evento.getUltimoErro())
                .isEqualTo("ExecutionException");

        assertThat(evento.getProximaTentativaEm())
                .isBetween(
                        antes.plusSeconds(5),
                        depois.plusSeconds(5)
                );

        verify(repository).save(evento);

        verify(repository, never())
                .saveAndFlush(any(OutboxEvent.class));
    }

    // ==========================================
    // BACKOFF EXPONENCIAL
    // ==========================================

    @ParameterizedTest
    @CsvSource({
            "0, 5",
            "1, 10",
            "2, 20",
            "3, 40",
            "4, 80",
            "5, 160",
            "6, 300",
            "7, 300",
            "8, 300"
    })
    @DisplayName("Deve calcular corretamente o backoff")
    void deveCalcularBackoff(
            int tentativasAnteriores,
            long atrasoEsperado
    ) {

        var evento = criarEvento(
                tentativasAnteriores
        );

        when(repository.buscarProximoEvento())
                .thenReturn(Optional.of(evento));

        when(kafkaTemplate.send(
                TOPICO,
                PAGAMENTO_ID.toString(),
                PAYLOAD
        )).thenReturn(
                CompletableFuture.failedFuture(
                        new IllegalStateException(
                                "Falha temporaria"
                        )
                )
        );

        Instant antes = Instant.now();

        boolean resultado =
                service.publicarProximoEvento();

        Instant depois = Instant.now();

        assertThat(resultado).isTrue();

        assertThat(evento.getTentativas())
                .isEqualTo(tentativasAnteriores + 1);

        assertThat(evento.getStatus())
                .isEqualTo(StatusOutbox.PENDENTE);

        assertThat(evento.getProximaTentativaEm())
                .isBetween(
                        antes.plusSeconds(atrasoEsperado),
                        depois.plusSeconds(atrasoEsperado)
                );

        verify(repository).save(evento);
    }

    // ==========================================
    // LIMITE DE TENTATIVAS
    // ==========================================

    @Test
    @DisplayName("Deve marcar FALHA na decima tentativa")
    void deveMarcarFalhaAoAtingirLimite() {

        var evento = criarEvento(9);

        when(repository.buscarProximoEvento())
                .thenReturn(Optional.of(evento));

        when(kafkaTemplate.send(
                TOPICO,
                PAGAMENTO_ID.toString(),
                PAYLOAD
        )).thenReturn(
                CompletableFuture.failedFuture(
                        new IllegalStateException(
                                "Kafka indisponivel"
                        )
                )
        );

        boolean resultado =
                service.publicarProximoEvento();

        assertThat(resultado).isTrue();

        assertThat(evento.getTentativas())
                .isEqualTo(10);

        assertThat(evento.getStatus())
                .isEqualTo(StatusOutbox.FALHA);

        assertThat(evento.getPublicadoEm())
                .isNull();

        assertThat(evento.getUltimoErro())
                .isNotBlank();

        verify(repository).save(evento);

        verify(repository, never())
                .saveAndFlush(any(OutboxEvent.class));
    }

    // ==========================================
    // LIMITE CONFIGURAVEL
    // ==========================================

    @Test
    @DisplayName("Deve respeitar limite configurado")
    void deveRespeitarLimiteConfigurado() {

        ReflectionTestUtils.setField(
                service,
                "maxAttempts",
                3
        );

        var evento = criarEvento(2);

        when(repository.buscarProximoEvento())
                .thenReturn(Optional.of(evento));

        when(kafkaTemplate.send(
                TOPICO,
                PAGAMENTO_ID.toString(),
                PAYLOAD
        )).thenReturn(
                CompletableFuture.failedFuture(
                        new IllegalStateException(
                                "Falha de publicacao"
                        )
                )
        );

        service.publicarProximoEvento();

        assertThat(evento.getTentativas())
                .isEqualTo(3);

        assertThat(evento.getStatus())
                .isEqualTo(StatusOutbox.FALHA);

        verify(repository).save(evento);
    }

    // ==========================================
    // TIMEOUT
    // ==========================================

    @Test
    @DisplayName("Nao deve marcar publicado quando houver timeout")
    void deveTratarTimeout() throws Exception {

        var evento = criarEvento(0);

        when(repository.buscarProximoEvento())
                .thenReturn(Optional.of(evento));

        when(kafkaTemplate.send(
                TOPICO,
                PAGAMENTO_ID.toString(),
                PAYLOAD
        )).thenReturn(future);

        when(future.get(12, TimeUnit.SECONDS))
                .thenThrow(
                        new TimeoutException(
                                "Confirmacao nao recebida"
                        )
                );

        boolean resultado =
                service.publicarProximoEvento();

        assertThat(resultado).isTrue();

        assertThat(evento.getStatus())
                .isEqualTo(StatusOutbox.PENDENTE);

        assertThat(evento.getTentativas())
                .isEqualTo(1);

        assertThat(evento.getUltimoErro())
                .isEqualTo("TimeoutException");

        assertThat(evento.getPublicadoEm())
                .isNull();

        verify(repository).save(evento);

        verify(repository, never())
                .saveAndFlush(any(OutboxEvent.class));
    }

    // ==========================================
    // INTERRUPCAO DA THREAD
    // ==========================================

    @Test
    @DisplayName("Deve preservar interrupcao da thread")
    void devePreservarInterrupcao()
            throws Exception {

        var evento = criarEvento(0);

        when(repository.buscarProximoEvento())
                .thenReturn(Optional.of(evento));

        when(kafkaTemplate.send(
                TOPICO,
                PAGAMENTO_ID.toString(),
                PAYLOAD
        )).thenReturn(future);

        when(future.get(12, TimeUnit.SECONDS))
                .thenThrow(
                        new InterruptedException(
                                "Thread interrompida"
                        )
                );

        try {

            boolean resultado =
                    service.publicarProximoEvento();

            assertThat(resultado).isFalse();

            assertThat(
                    Thread.currentThread().isInterrupted()
            ).isTrue();

            assertThat(evento.getStatus())
                    .isEqualTo(StatusOutbox.PENDENTE);

            assertThat(evento.getTentativas())
                    .isEqualTo(1);

            assertThat(evento.getUltimoErro())
                    .isEqualTo("InterruptedException");

            verify(repository).save(evento);

        } finally {

            // Evita contaminar os proximos testes.
            Thread.interrupted();
        }
    }

    // ==========================================
    // RECUPERACAO DO KAFKA
    // ==========================================

    @Test
    @DisplayName("Deve publicar apos recuperacao do Kafka")
    void devePublicarAposRecuperacao() {

        var evento = criarEvento(4);

        evento.setUltimoErro(
                "TimeoutException"
        );

        when(repository.buscarProximoEvento())
                .thenReturn(Optional.of(evento));

        when(kafkaTemplate.send(
                TOPICO,
                PAGAMENTO_ID.toString(),
                PAYLOAD
        )).thenReturn(
                CompletableFuture.completedFuture(
                        criarSendResult()
                )
        );

        boolean resultado =
                service.publicarProximoEvento();

        assertThat(resultado).isTrue();

        assertThat(evento.getStatus())
                .isEqualTo(StatusOutbox.PUBLICADO);

        assertThat(evento.getTentativas())
                .isEqualTo(5);

        assertThat(evento.getPublicadoEm())
                .isNotNull();

        assertThat(evento.getUltimoErro())
                .isNull();

        verify(repository).saveAndFlush(evento);
    }

    // ==========================================
    // FACTORY METHODS
    // ==========================================

    private OutboxEvent criarEvento(
            int tentativas
    ) {

        var evento = new OutboxEvent();

        evento.setId(EVENTO_ID);
        evento.setAggregateId(PAGAMENTO_ID);
        evento.setAggregateType("PAGAMENTO");
        evento.setEventType("PAGAMENTO_APROVADO");
        evento.setTopic(TOPICO);
        evento.setPayload(PAYLOAD);
        evento.setStatus(StatusOutbox.PENDENTE);
        evento.setTentativas(tentativas);
        evento.setCriadoEm(Instant.now());
        evento.setProximaTentativaEm(Instant.now());

        return evento;
    }

    private SendResult<String, String> criarSendResult() {

        var record = new ProducerRecord<>(
                TOPICO,
                PAGAMENTO_ID.toString(),
                PAYLOAD
        );

        var metadata = new RecordMetadata(
                new TopicPartition(TOPICO, 0),
                100L,
                0,
                System.currentTimeMillis(),
                -1,
                -1
        );

        return new SendResult<>(
                record,
                metadata
        );
    }
}
