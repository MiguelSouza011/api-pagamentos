package com.miguelsouza.pagamentos.repository;

import com.miguelsouza.pagamentos.model.Pagamento;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import com.miguelsouza.pagamentos.model.enums.TipoPagamento;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Testcontainers
@ActiveProfiles("test")
@AutoConfigureTestDatabase(
        replace = AutoConfigureTestDatabase.Replace.NONE
)
@DisplayName("Persistencia financeira com PostgreSQL")
class PagamentoRepositoryTest {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:18")
                    .withDatabaseName("icompras_test")
                    .withUsername("test")
                    .withPassword("test");

    @Autowired
    private PagamentoRepository repository;

    @Autowired
    private EntityManager entityManager;

    private static final Long CODIGO_CLIENTE = 7L;

    private static final Long CODIGO_PEDIDO = 11L;

    private static final BigDecimal VALOR =
            new BigDecimal("150.00");

    // ========================================
    // PERSISTENCIA
    // ========================================

    @Test
    @DisplayName("Deve persistir pagamento corretamente")
    void devePersistirPagamento() {

        var pagamento = criarPagamento(
                CODIGO_PEDIDO,
                CODIGO_CLIENTE,
                StatusPagamento.PENDENTE,
                "chave-001"
        );

        var salvo = repository.saveAndFlush(pagamento);

        UUID id = salvo.getId();

        entityManager.clear();

        var encontrado = repository.findById(id)
                .orElseThrow();

        assertThat(encontrado.getId())
                .isNotNull();

        assertThat(encontrado.getCodigoPedido())
                .isEqualTo(CODIGO_PEDIDO);

        assertThat(encontrado.getCodigoCliente())
                .isEqualTo(CODIGO_CLIENTE);

        assertThat(encontrado.getValor())
                .isEqualByComparingTo(VALOR);

        assertThat(encontrado.getStatus())
                .isEqualTo(StatusPagamento.PENDENTE);

        assertThat(encontrado.getCriadoEm())
                .isNotNull();

        assertThat(encontrado.getAtualizadoEm())
                .isNotNull();

        assertThat(encontrado.getVersion())
                .isEqualTo(0L);
    }

    // ========================================
    // IDEMPOTENCIA
    // ========================================

    @Test
    @DisplayName("Deve impedir chave de idempotencia duplicada")
    void deveImpedirChaveDuplicada() {

        repository.saveAndFlush(
                criarPagamento(
                        11L,
                        CODIGO_CLIENTE,
                        StatusPagamento.PENDENTE,
                        "chave-duplicada"
                )
        );

        var segundo = criarPagamento(
                12L,
                CODIGO_CLIENTE,
                StatusPagamento.PENDENTE,
                "chave-duplicada"
        );

        assertThatThrownBy(() ->
                repository.saveAndFlush(segundo)
        ).isInstanceOf(
                DataIntegrityViolationException.class
        ).hasStackTraceContaining(
                "uk_pagamento_idempotencia"
        );
    }

    @Test
    @DisplayName("Deve localizar pagamento pela chave")
    void deveBuscarPorChaveIdempotencia() {

        var salvo = repository.saveAndFlush(
                criarPagamento(
                        CODIGO_PEDIDO,
                        CODIGO_CLIENTE,
                        StatusPagamento.PENDENTE,
                        "chave-consulta"
                )
        );

        entityManager.clear();

        var encontrado =
                repository.findByChaveIdempotencia(
                        "chave-consulta"
                );

        assertThat(encontrado)
                .isPresent();

        assertThat(encontrado.orElseThrow().getId())
                .isEqualTo(salvo.getId());
    }

    // ========================================
    // PAGAMENTO ATIVO
    // ========================================

    @ParameterizedTest
    @EnumSource(
            value = StatusPagamento.class,
            names = {
                    "CRIADO",
                    "PROCESSANDO",
                    "PENDENTE",
                    "APROVADO",
                    "INDETERMINADO"
            }
    )
    @DisplayName("Deve impedir segundo pagamento ativo")
    void deveImpedirSegundoPagamentoAtivo(
            StatusPagamento status
    ) {

        repository.saveAndFlush(
                criarPagamento(
                        CODIGO_PEDIDO,
                        CODIGO_CLIENTE,
                        status,
                        "primeiro-pagamento"
                )
        );

        var segundo = criarPagamento(
                CODIGO_PEDIDO,
                CODIGO_CLIENTE,
                StatusPagamento.PENDENTE,
                "segundo-pagamento"
        );

        assertThatThrownBy(() ->
                repository.saveAndFlush(segundo)
        ).isInstanceOf(
                DataIntegrityViolationException.class
        ).hasStackTraceContaining(
                "uk_pagamento_ativo_pedido"
        );
    }

    @ParameterizedTest
    @EnumSource(
            value = StatusPagamento.class,
            names = {
                    "RECUSADO",
                    "CANCELADO",
                    "ERRO_INTEGRACAO"
            }
    )
    @DisplayName("Indice deve permitir novo pagamento apos estado inativo")
    void devePermitirNovaTentativa(
            StatusPagamento status
    ) {

        repository.saveAndFlush(
                criarPagamento(
                        CODIGO_PEDIDO,
                        CODIGO_CLIENTE,
                        status,
                        "primeira-tentativa"
                )
        );

        repository.saveAndFlush(
                criarPagamento(
                        CODIGO_PEDIDO,
                        CODIGO_CLIENTE,
                        StatusPagamento.PENDENTE,
                        "segunda-tentativa"
                )
        );

        var pagamentos =
                repository.findAllByCodigoPedido(
                        CODIGO_PEDIDO
                );

        assertThat(pagamentos)
                .hasSize(2);

        assertThat(pagamentos)
                .extracting(Pagamento::getStatus)
                .containsExactlyInAnyOrder(
                        status,
                        StatusPagamento.PENDENTE
                );
    }

    // ========================================
    // ISOLAMENTO POR CLIENTE
    // ========================================

    @Test
    @DisplayName("Deve localizar pagamento do proprietario")
    void deveConsultarPagamentoProprio() {

        var salvo = repository.saveAndFlush(
                criarPagamento(
                        CODIGO_PEDIDO,
                        CODIGO_CLIENTE,
                        StatusPagamento.PENDENTE,
                        "pagamento-proprio"
                )
        );

        entityManager.clear();

        assertThat(
                repository.findByIdAndCodigoCliente(
                        salvo.getId(),
                        CODIGO_CLIENTE
                )
        ).isPresent();
    }

    @Test
    @DisplayName("Nao deve localizar pagamento de outro cliente")
    void deveIsolarPagamentoDeOutroCliente() {

        var salvo = repository.saveAndFlush(
                criarPagamento(
                        CODIGO_PEDIDO,
                        CODIGO_CLIENTE,
                        StatusPagamento.PENDENTE,
                        "pagamento-privado"
                )
        );

        entityManager.clear();

        assertThat(
                repository.findByIdAndCodigoCliente(
                        salvo.getId(),
                        999L
                )
        ).isEmpty();
    }

    // ========================================
    // IDENTIFICADOR EXTERNO
    // ========================================

    @Test
    @DisplayName("Deve impedir identificador externo duplicado")
    void deveImpedirIdExternoDuplicado() {

        var primeiro = criarPagamento(
                11L,
                CODIGO_CLIENTE,
                StatusPagamento.PENDENTE,
                "chave-externa-1"
        );

        primeiro.setIdExterno("payments_123");

        repository.saveAndFlush(primeiro);

        var segundo = criarPagamento(
                12L,
                CODIGO_CLIENTE,
                StatusPagamento.PENDENTE,
                "chave-externa-2"
        );

        segundo.setIdExterno("payments_123");

        assertThatThrownBy(() ->
                repository.saveAndFlush(segundo)
        ).isInstanceOf(
                DataIntegrityViolationException.class
        ).hasStackTraceContaining(
                "uk_pagamento_id_externo"
        );
    }

    // ========================================
    // CONTROLE DE VERSAO
    // ========================================

    @Test
    @DisplayName("Deve incrementar versao ao atualizar pagamento")
    void deveIncrementarVersao() {

        var pagamento = repository.saveAndFlush(
                criarPagamento(
                        CODIGO_PEDIDO,
                        CODIGO_CLIENTE,
                        StatusPagamento.PENDENTE,
                        "controle-versao"
                )
        );

        UUID id = pagamento.getId();

        Long versaoAnterior = pagamento.getVersion();

        pagamento.setStatus(
                StatusPagamento.PROCESSANDO
        );

        repository.saveAndFlush(pagamento);

        entityManager.clear();

        var atualizado = repository.findById(id)
                .orElseThrow();

        assertThat(atualizado.getVersion())
                .isEqualTo(versaoAnterior + 1);

        assertThat(atualizado.getStatus())
                .isEqualTo(
                        StatusPagamento.PROCESSANDO
                );
    }

    // ========================================
    // BLOQUEIO PESSIMISTA
    // ========================================

    @Test
    @DisplayName("Deve buscar pagamento para atualizacao")
    void deveBuscarParaAtualizacao() {

        var salvo = repository.saveAndFlush(
                criarPagamento(
                        CODIGO_PEDIDO,
                        CODIGO_CLIENTE,
                        StatusPagamento.PENDENTE,
                        "pagamento-lock"
                )
        );

        entityManager.clear();

        var encontrado =
                repository.buscarParaAtualizacao(
                        salvo.getId(),
                        CODIGO_CLIENTE
                );

        assertThat(encontrado)
                .isPresent();

        assertThat(encontrado.orElseThrow().getId())
                .isEqualTo(salvo.getId());
    }

    // ========================================
    // CONSULTA DE PAGAMENTOS ATIVOS
    // ========================================

    @Test
    @DisplayName("Deve identificar pagamento ativo")
    void deveIdentificarPagamentoAtivo() {

        repository.saveAndFlush(
                criarPagamento(
                        CODIGO_PEDIDO,
                        CODIGO_CLIENTE,
                        StatusPagamento.PENDENTE,
                        "pagamento-ativo"
                )
        );

        boolean existe =
                repository.existsByCodigoPedidoAndStatusIn(
                        CODIGO_PEDIDO,
                        List.of(
                                StatusPagamento.CRIADO,
                                StatusPagamento.PROCESSANDO,
                                StatusPagamento.PENDENTE,
                                StatusPagamento.APROVADO,
                                StatusPagamento.INDETERMINADO
                        )
                );

        assertThat(existe).isTrue();
    }

    // ========================================
    // INTEGRIDADE FINANCEIRA
    // ========================================

    @Test
    @DisplayName("Banco deve rejeitar valor negativo")
    void deveRejeitarValorNegativo() {

        var pagamento = criarPagamento(
                CODIGO_PEDIDO,
                CODIGO_CLIENTE,
                StatusPagamento.PENDENTE,
                "valor-invalido"
        );

        pagamento.setValor(
                new BigDecimal("-150.00")
        );

        assertThatThrownBy(() ->
                repository.saveAndFlush(pagamento)
        ).isInstanceOf(
                DataIntegrityViolationException.class
        ).hasStackTraceContaining(
                "ck_pagamento_valor"
        );
    }

    // ========================================
    // FACTORY METHOD
    // ========================================

    private Pagamento criarPagamento(
            Long codigoPedido,
            Long codigoCliente,
            StatusPagamento status,
            String chave
    ) {

        var pagamento = new Pagamento();

        pagamento.setCodigoPedido(codigoPedido);
        pagamento.setCodigoCliente(codigoCliente);
        pagamento.setValor(VALOR);
        pagamento.setMoeda("BRL");
        pagamento.setStatus(status);
        pagamento.setTipoPagamento(TipoPagamento.PIX);
        pagamento.setProvedor("JUNTOS_SE_FAZ");
        pagamento.setChaveIdempotencia(chave);
        pagamento.setHashRequisicao("a".repeat(64));

        return pagamento;
    }
}
