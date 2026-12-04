package com.miguelsouza.pagamentos.service;

import com.miguelsouza.pagamentos.dtos.GatewayPagamentoResponse;
import com.miguelsouza.pagamentos.model.OutboxEvent;
import com.miguelsouza.pagamentos.model.Pagamento;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import com.miguelsouza.pagamentos.model.enums.TipoPagamento;
import com.miguelsouza.pagamentos.repository.OutboxEventRepository;
import com.miguelsouza.pagamentos.repository.PagamentoRepository;
import com.miguelsouza.pagamentos.validator.StatusPagamentoValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;


@SpringBootTest(
        classes = PagamentoOutboxIntegrationTest.TestApplication.class,
        properties = {
                "spring.main.web-application-type=none",
                "spring.jpa.hibernate.ddl-auto=validate",
                "spring.flyway.enabled=true"
        }
)
@ActiveProfiles("test")
@Testcontainers
class PagamentoOutboxIntegrationTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:18")
                    .withDatabaseName("icompras_outbox_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private PagamentoRepository pagamentos;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private OutboxEventRepository eventos;

    @Autowired
    private PagamentoPersistenceService persistenceService;

    @Autowired
    private PlatformTransactionManager transactionManager;

    private TransactionTemplate transacao() {
        return new TransactionTemplate(transactionManager);
    }

    @BeforeEach
    void limparBanco() {

        transacao().executeWithoutResult(status -> {

            eventos.deleteAllInBatch();

            pagamentos.deleteAllInBatch();
        });
    }

    @Test
    void devePersistirPagamentoAprovadoEEventoNaMesmaTransacao() {

        UUID id = prepararPagamento();

        var response = respostaAprovada(id);

        transacao().executeWithoutResult(status ->
                persistenceService.atualizarResposta(
                        id,
                        response,
                        StatusPagamento.APROVADO
                )
        );

        transacao().execute(status -> {

            var pagamento = pagamentos.findById(id).orElseThrow();

            assertThat(pagamento.getStatus())
                    .isEqualTo(StatusPagamento.APROVADO);

            assertThat(pagamento.getAprovadoEm())
                    .isNotNull();

            var outbox = eventos.findAllByAggregateIdAndEventType(
                    id,
                    "PAGAMENTO_APROVADO"
            );

            assertThat(outbox)
                    .hasSize(1);

            OutboxEvent evento = outbox.getFirst();

            assertThat(evento.getAggregateId())
                    .isEqualTo(id);

            assertThat(evento.getEventType())
                    .isEqualTo("PAGAMENTO_APROVADO");

            assertThat(evento.getTopic())
                    .isEqualTo("pagamentos-aprovados");

            assertThat(evento.getPayload())
                    .contains(id.toString());

            return null;
        });
    }

    @Test
    @DisplayName("Deve reverter aprovacao quando Outbox falhar")
    void deveFazerRollbackQuandoRegistroOutboxFalhar() {

        UUID id = prepararPagamento();

        // Restricao exclusiva do banco temporario de teste.
        jdbcTemplate.execute("""
            ALTER TABLE outbox_events
            ADD CONSTRAINT ck_teste_falha_outbox
            CHECK (event_type <> 'PAGAMENTO_APROVADO')
            """);

        try {

            var response = respostaAprovada(id);

            assertThatThrownBy(() ->
                    transacao().executeWithoutResult(status ->

                            persistenceService.atualizarResposta(
                                    id,
                                    response,
                                    StatusPagamento.APROVADO
                            )
                    )
            ).isInstanceOf(DataIntegrityViolationException.class)
                    .hasStackTraceContaining("ck_teste_falha_outbox");

            transacao().executeWithoutResult(status -> {

                var pagamento = pagamentos.findById(id)
                        .orElseThrow();

                assertThat(pagamento.getStatus())
                        .isEqualTo(StatusPagamento.PROCESSANDO);

                assertThat(pagamento.getAprovadoEm())
                        .isNull();

                assertThat(pagamento.getIdExterno())
                        .isNull();

                assertThat(
                        eventos.findAllByAggregateIdAndEventType(
                                id,
                                "PAGAMENTO_APROVADO"
                        )
                ).isEmpty();
            });

        } finally {

            jdbcTemplate.execute("""
                ALTER TABLE outbox_events
                DROP CONSTRAINT IF EXISTS ck_teste_falha_outbox
                """);
        }
    }

    private UUID prepararPagamento() {

        return transacao().execute(status -> {

            var pagamento = new Pagamento();

            pagamento.setCodigoPedido(
                    Math.abs(UUID.randomUUID().getMostSignificantBits())
            );

            pagamento.setCodigoCliente(7L);
            pagamento.setValor(new BigDecimal("150.00"));
            pagamento.setMoeda("BRL");
            pagamento.setStatus(StatusPagamento.PROCESSANDO);
            pagamento.setTipoPagamento(TipoPagamento.PIX);
            pagamento.setProvedor("JUNTOS_SE_FAZ");
            pagamento.setChaveIdempotencia(UUID.randomUUID().toString());
            pagamento.setHashRequisicao("a".repeat(64));

            return pagamentos.saveAndFlush(pagamento).getId();
        });
    }

    private GatewayPagamentoResponse respostaAprovada(UUID id) {

        return new GatewayPagamentoResponse(
                "payments_" + id,
                "payments",
                "approved",
                new BigDecimal("150.00"),
                "BRL",
                id.toString(),
                "pix",
                "staging",
                true,
                Instant.now(),
                "SIMULATED_PIX_NOT_PAYABLE"
        );
    }

    @SpringBootApplication(
            scanBasePackages = "com.miguelsouza.pagamentos.repository"
    )
    @EnableJpaRepositories(
            basePackages = "com.miguelsouza.pagamentos.repository"
    )
    @EntityScan(
            basePackages = "com.miguelsouza.pagamentos.model"
    )
    @Import({
            PagamentoPersistenceService.class,
            OutboxService.class,
            StatusPagamentoValidator.class
    })
    static class TestApplication {

        @Bean
        ObjectMapper objectMapper() {
            return new ObjectMapper();
        }
    }

    @Test
    @DisplayName("Nao deve duplicar evento de pagamento aprovado")
    void naoDeveDuplicarEventoDeAprovacao() {

        UUID id = prepararPagamento();

        var response = respostaAprovada(id);

        transacao().executeWithoutResult(status ->

                persistenceService.atualizarResposta(
                        id,
                        response,
                        StatusPagamento.APROVADO
                )
        );

        Instant primeiraAprovacao = transacao().execute(status ->
                pagamentos.findById(id)
                        .orElseThrow()
                        .getAprovadoEm()
        );

        // Repeticao da mesma resposta do provedor.
        transacao().executeWithoutResult(status ->

                persistenceService.atualizarResposta(
                        id,
                        response,
                        StatusPagamento.APROVADO
                )
        );

        transacao().executeWithoutResult(status -> {

            var pagamento = pagamentos.findById(id)
                    .orElseThrow();

            assertThat(pagamento.getStatus())
                    .isEqualTo(StatusPagamento.APROVADO);

            assertThat(pagamento.getAprovadoEm())
                    .isEqualTo(primeiraAprovacao);

            var outbox = eventos.findAllByAggregateIdAndEventType(
                    id,
                    "PAGAMENTO_APROVADO"
            );

            assertThat(outbox).hasSize(1);
        });
    }
}
