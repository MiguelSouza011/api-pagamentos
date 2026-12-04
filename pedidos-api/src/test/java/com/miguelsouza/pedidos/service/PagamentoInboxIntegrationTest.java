package com.miguelsouza.pedidos.service;

import com.miguelsouza.pedidos.exception.EventoInvalidoException;
import com.miguelsouza.pedidos.model.Pedido;
import com.miguelsouza.pedidos.model.enums.StatusPedido;
import com.miguelsouza.pedidos.repository.EventoProcessadoRepository;
import com.miguelsouza.pedidos.repository.PedidoRepository;
import com.miguelsouza.pedidos.subscriber.representation.PagamentoAprovadoEvent;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(
        classes = PagamentoInboxIntegrationTest.TestApplication.class,
        properties = {
                "spring.main.web-application-type=none",
                "spring.jpa.hibernate.ddl-auto=create-drop"
        }
)
@Testcontainers
@ActiveProfiles("test")
@DisplayName("Transactional Inbox com PostgreSQL")
class PagamentoInboxIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:18")
                    .withDatabaseName("icompras_inbox_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private PedidoRepository pedidoRepository;

    @Autowired
    private EventoProcessadoRepository eventoRepository;

    @Autowired
    private AtualizacaoStatusPagamentoService service;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private static final Long CODIGO_CLIENTE = 7L;

    private static final BigDecimal VALOR =
            new BigDecimal("150.00");

    @BeforeEach
    void limparBanco() {

        eventoRepository.deleteAllInBatch();

        jdbcTemplate.update("DELETE FROM item_pedido");

        pedidoRepository.deleteAllInBatch();
    }

    // ==========================================
    // CONFIRMACAO FINANCEIRA
    // ==========================================

    @Test
    @DisplayName("Deve confirmar pedido e registrar evento")
    void deveConfirmarPedidoERegistrarEvento() {

        Long codigoPedido = criarPedido();

        UUID pagamentoId = UUID.randomUUID();

        UUID eventId = UUID.randomUUID();

        var evento = criarEvento(
                eventId,
                pagamentoId,
                codigoPedido,
                VALOR
        );

        service.processarPagamentoAprovado(evento);

        var pedido = pedidoRepository
                .findById(codigoPedido)
                .orElseThrow();

        assertThat(pedido.getStatus())
                .isEqualTo(StatusPedido.PAGO);

        assertThat(pedido.getPagamentoId())
                .isEqualTo(pagamentoId);

        assertThat(pedido.getTotal())
                .isEqualByComparingTo(VALOR);

        var eventoProcessado = eventoRepository
                .findById(eventId)
                .orElseThrow();

        assertThat(eventoProcessado.getEventType())
                .isEqualTo("PAGAMENTO_APROVADO");

        assertThat(eventoProcessado.getAggregateId())
                .isEqualTo(pagamentoId);

        assertThat(eventoProcessado.getCodigoPedido())
                .isEqualTo(codigoPedido);

        assertThat(eventoProcessado.getProcessadoEm())
                .isNotNull();

        assertThat(eventoRepository.count())
                .isEqualTo(1);
    }

    // ==========================================
    // IDEMPOTENCIA TECNICA
    // ==========================================

    @Test
    @DisplayName("Deve ignorar o mesmo evento recebido duas vezes")
    void deveIgnorarEventoDuplicado() {

        Long codigoPedido = criarPedido();

        UUID pagamentoId = UUID.randomUUID();

        UUID eventId = UUID.randomUUID();

        var evento = criarEvento(
                eventId,
                pagamentoId,
                codigoPedido,
                VALOR
        );

        service.processarPagamentoAprovado(evento);

        var primeiroProcessamento = pedidoRepository
                .findById(codigoPedido)
                .orElseThrow();

        Long versaoAnterior =
                primeiroProcessamento.getVersion();

        service.processarPagamentoAprovado(evento);

        var pedido = pedidoRepository
                .findById(codigoPedido)
                .orElseThrow();

        assertThat(pedido.getStatus())
                .isEqualTo(StatusPedido.PAGO);

        assertThat(pedido.getPagamentoId())
                .isEqualTo(pagamentoId);

        assertThat(pedido.getVersion())
                .isEqualTo(versaoAnterior);

        assertThat(eventoRepository.count())
                .isEqualTo(1);
    }

    // ==========================================
    // IDEMPOTENCIA DE NEGOCIO
    // ==========================================

    @Test
    @DisplayName("Deve aceitar novo evento do mesmo pagamento")
    void deveAceitarNovoEventoDoMesmoPagamento() {

        Long codigoPedido = criarPedido();

        UUID pagamentoId = UUID.randomUUID();

        var primeiroEvento = criarEvento(
                UUID.randomUUID(),
                pagamentoId,
                codigoPedido,
                VALOR
        );

        var segundoEvento = criarEvento(
                UUID.randomUUID(),
                pagamentoId,
                codigoPedido,
                VALOR
        );

        service.processarPagamentoAprovado(
                primeiroEvento
        );

        Long versaoAnterior = pedidoRepository
                .findById(codigoPedido)
                .orElseThrow()
                .getVersion();

        service.processarPagamentoAprovado(
                segundoEvento
        );

        var pedido = pedidoRepository
                .findById(codigoPedido)
                .orElseThrow();

        assertThat(pedido.getStatus())
                .isEqualTo(StatusPedido.PAGO);

        assertThat(pedido.getPagamentoId())
                .isEqualTo(pagamentoId);

        assertThat(pedido.getVersion())
                .isEqualTo(versaoAnterior);

        assertThat(eventoRepository.count())
                .isEqualTo(2);

        assertThat(eventoRepository.existsById(
                primeiroEvento.eventId()
        )).isTrue();

        assertThat(eventoRepository.existsById(
                segundoEvento.eventId()
        )).isTrue();
    }

    // ==========================================
    // ROLLBACK POR VALOR DIVERGENTE
    // ==========================================

    @Test
    @DisplayName("Deve reverter Inbox quando valor divergir")
    void deveFazerRollbackPorValorDivergente() {

        Long codigoPedido = criarPedido();

        UUID eventId = UUID.randomUUID();

        var evento = criarEvento(
                eventId,
                UUID.randomUUID(),
                codigoPedido,
                new BigDecimal("149.99")
        );

        assertThatThrownBy(() ->
                service.processarPagamentoAprovado(evento)
        ).isInstanceOf(EventoInvalidoException.class)
                .hasMessageContaining(
                        "Valor do pagamento difere"
                );

        var pedido = pedidoRepository
                .findById(codigoPedido)
                .orElseThrow();

        assertThat(pedido.getStatus())
                .isEqualTo(StatusPedido.REALIZADO);

        assertThat(pedido.getPagamentoId())
                .isNull();

        assertThat(eventoRepository.existsById(eventId))
                .isFalse();

        assertThat(eventoRepository.count())
                .isZero();
    }

    // ==========================================
    // PEDIDO INEXISTENTE
    // ==========================================

    @Test
    @DisplayName("Deve reverter Inbox quando pedido nao existir")
    void deveFazerRollbackPorPedidoInexistente() {

        UUID eventId = UUID.randomUUID();

        var evento = criarEvento(
                eventId,
                UUID.randomUUID(),
                Long.MAX_VALUE,
                VALOR
        );

        assertThatThrownBy(() ->
                service.processarPagamentoAprovado(evento)
        ).isInstanceOf(EventoInvalidoException.class)
                .hasMessageContaining("Pedido nao encontrado");

        assertThat(eventoRepository.existsById(eventId))
                .isFalse();

        assertThat(eventoRepository.count())
                .isZero();
    }

    // ==========================================
    // SEGUNDO PAGAMENTO
    // ==========================================

    @Test
    @DisplayName("Deve impedir pagamento diferente no mesmo pedido")
    void deveImpedirSegundoPagamento() {

        Long codigoPedido = criarPedido();

        UUID primeiroPagamento = UUID.randomUUID();

        var primeiroEvento = criarEvento(
                UUID.randomUUID(),
                primeiroPagamento,
                codigoPedido,
                VALOR
        );

        service.processarPagamentoAprovado(
                primeiroEvento
        );

        var segundoEvento = criarEvento(
                UUID.randomUUID(),
                UUID.randomUUID(),
                codigoPedido,
                VALOR
        );

        assertThatThrownBy(() ->
                service.processarPagamentoAprovado(
                        segundoEvento
                )
        ).isInstanceOf(EventoInvalidoException.class)
                .hasMessageContaining(
                        "Pedido possui pagamento diferente"
                );

        var pedido = pedidoRepository
                .findById(codigoPedido)
                .orElseThrow();

        assertThat(pedido.getPagamentoId())
                .isEqualTo(primeiroPagamento);

        assertThat(pedido.getStatus())
                .isEqualTo(StatusPedido.PAGO);

        assertThat(eventoRepository.count())
                .isEqualTo(1);

        assertThat(eventoRepository.existsById(
                segundoEvento.eventId()
        )).isFalse();
    }

    // ==========================================
    // FALHA REAL NO POSTGRESQL
    // ==========================================

    @Test
    @DisplayName("Deve reverter Inbox quando update do pedido falhar")
    void deveFazerRollbackQuandoUpdateFalhar() {

        Long codigoPedido = criarPedido();

        UUID eventId = UUID.randomUUID();

        var evento = criarEvento(
                eventId,
                UUID.randomUUID(),
                codigoPedido,
                VALOR
        );

        jdbcTemplate.execute("""
                ALTER TABLE pedido
                ADD CONSTRAINT ck_teste_bloqueio_pagamento
                CHECK (status <> 'PAGO')
                """);

        try {

            assertThatThrownBy(() ->
                    service.processarPagamentoAprovado(evento)
            ).isInstanceOf(
                    DataIntegrityViolationException.class
            ).hasStackTraceContaining(
                    "ck_teste_bloqueio_pagamento"
            );

            var pedido = pedidoRepository
                    .findById(codigoPedido)
                    .orElseThrow();

            assertThat(pedido.getStatus())
                    .isEqualTo(StatusPedido.REALIZADO);

            assertThat(pedido.getPagamentoId())
                    .isNull();

            assertThat(eventoRepository.existsById(eventId))
                    .isFalse();

            assertThat(eventoRepository.count())
                    .isZero();

        } finally {

            jdbcTemplate.execute("""
                    ALTER TABLE pedido
                    DROP CONSTRAINT IF EXISTS
                    ck_teste_bloqueio_pagamento
                    """);
        }
    }

    // ==========================================
    // FACTORY METHODS
    // ==========================================

    private Long criarPedido() {

        var pedido = new Pedido();

        pedido.setCodigoCliente(CODIGO_CLIENTE);

        pedido.setTotal(VALOR);

        pedido.setStatus(StatusPedido.REALIZADO);

        pedido.setDataPedido(LocalDateTime.now());

        return pedidoRepository
                .saveAndFlush(pedido)
                .getCodigo();
    }

    private PagamentoAprovadoEvent criarEvento(
            UUID eventId,
            UUID pagamentoId,
            Long codigoPedido,
            BigDecimal valor
    ) {

        return new PagamentoAprovadoEvent(
                eventId,
                1,
                pagamentoId,
                codigoPedido,
                CODIGO_CLIENTE,
                valor,
                "BRL",
                "PIX",
                "JUNTOS_SE_FAZ",
                Instant.now()
        );
    }

    // ==========================================
    // CONTEXTO ISOLADO DE PERSISTENCIA
    // ==========================================

    @SpringBootApplication(
            scanBasePackages =
                    "com.miguelsouza.pedidos.repository"
    )
    @EnableJpaRepositories(
            basePackages =
                    "com.miguelsouza.pedidos.repository"
    )
    @EntityScan(
            basePackages =
                    "com.miguelsouza.pedidos.model"
    )
    @Import(
            AtualizacaoStatusPagamentoService.class
    )
    static class TestApplication {
    }

    @Test
    @DisplayName("Deve processar evento duplicado simultaneo apenas uma vez")
    void deveProcessarEventoDuplicadoConcorrente()
            throws Exception {

        Long codigoPedido = criarPedido();

        UUID pagamentoId = UUID.randomUUID();

        var evento = criarEvento(
                UUID.randomUUID(),
                pagamentoId,
                codigoPedido,
                VALOR
        );

        var resultados = executarSimultaneamente(
                evento,
                evento
        );

        assertThat(resultados)
                .containsExactly(true, true);

        var pedido = pedidoRepository
                .findById(codigoPedido)
                .orElseThrow();

        assertThat(pedido.getStatus())
                .isEqualTo(StatusPedido.PAGO);

        assertThat(pedido.getPagamentoId())
                .isEqualTo(pagamentoId);

        assertThat(eventoRepository.count())
                .isEqualTo(1);

        assertThat(pedido.getVersion())
                .isEqualTo(1L);
    }

    @Test
    @DisplayName("Deve impedir pagamentos diferentes concorrentes")
    void deveImpedirPagamentosConcorrentes()
            throws Exception {

        Long codigoPedido = criarPedido();

        var primeiroEvento = criarEvento(
                UUID.randomUUID(),
                UUID.randomUUID(),
                codigoPedido,
                VALOR
        );

        var segundoEvento = criarEvento(
                UUID.randomUUID(),
                UUID.randomUUID(),
                codigoPedido,
                VALOR
        );

        var resultados = executarSimultaneamente(
                primeiroEvento,
                segundoEvento
        );

        assertThat(resultados)
                .containsExactlyInAnyOrder(true, false);

        var pedido = pedidoRepository
                .findById(codigoPedido)
                .orElseThrow();

        assertThat(pedido.getStatus())
                .isEqualTo(StatusPedido.PAGO);

        assertThat(pedido.getPagamentoId())
                .isIn(
                        primeiroEvento.pagamentoId(),
                        segundoEvento.pagamentoId()
                );

        assertThat(eventoRepository.count())
                .isEqualTo(1);

        var eventoProcessado = eventoRepository
                .findAll()
                .getFirst();

        assertThat(eventoProcessado.getAggregateId())
                .isEqualTo(pedido.getPagamentoId());
    }

    private List<Boolean> executarSimultaneamente(
            PagamentoAprovadoEvent primeiro,
            PagamentoAprovadoEvent segundo
    ) throws Exception {

        var executor = Executors.newFixedThreadPool(2);

        var preparados = new CountDownLatch(2);

        var iniciar = new CountDownLatch(1);

        try {

            Future<Boolean> resultado1 =
                    executor.submit(() ->
                            processarConcorrente(
                                    primeiro,
                                    preparados,
                                    iniciar
                            )
                    );

            Future<Boolean> resultado2 =
                    executor.submit(() ->
                            processarConcorrente(
                                    segundo,
                                    preparados,
                                    iniciar
                            )
                    );

            assertThat(
                    preparados.await(5, TimeUnit.SECONDS)
            ).isTrue();

            iniciar.countDown();

            return java.util.List.of(
                    resultado1.get(15, TimeUnit.SECONDS),
                    resultado2.get(15, TimeUnit.SECONDS)
            );

        } finally {

            iniciar.countDown();

            executor.shutdownNow();

            if (!executor.awaitTermination(
                    10,
                    TimeUnit.SECONDS
            )) {
                throw new IllegalStateException(
                        "Threads de teste nao finalizaram"
                );
            }
        }
    }

    private boolean processarConcorrente(
            PagamentoAprovadoEvent evento,
            CountDownLatch preparados,
            CountDownLatch iniciar
    ) throws InterruptedException {

        preparados.countDown();

        if (!iniciar.await(5, TimeUnit.SECONDS)) {

            throw new IllegalStateException(
                    "Timeout aguardando inicio do teste"
            );
        }

        try {

            service.processarPagamentoAprovado(evento);

            return true;

        } catch (EventoInvalidoException e) {

            if (!e.getMessage().contains(
                    "Pedido possui pagamento diferente"
            )) {
                throw e;
            }

            return false;
        }
    }
}