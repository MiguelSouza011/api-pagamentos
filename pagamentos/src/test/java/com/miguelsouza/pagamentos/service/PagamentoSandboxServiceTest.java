package com.miguelsouza.pagamentos.service;

import com.miguelsouza.pagamentos.dtos.GatewayPagamentoResponse;
import com.miguelsouza.pagamentos.dtos.PagamentoResponse;
import com.miguelsouza.pagamentos.exception.ConflitoException;
import com.miguelsouza.pagamentos.exception.IntegracaoException;
import com.miguelsouza.pagamentos.exception.RecursoNaoEncontradoException;
import com.miguelsouza.pagamentos.mapper.PagamentoMapper;
import com.miguelsouza.pagamentos.model.Pagamento;
import com.miguelsouza.pagamentos.model.enums.AcaoPagamento;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import com.miguelsouza.pagamentos.model.enums.TipoPagamento;
import com.miguelsouza.pagamentos.security.ClienteAutenticadoService;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Operacoes financeiras sandbox")
class PagamentoSandboxServiceTest {

    @Mock
    private PagamentoPersistenceService persistenceService;

    @Mock
    private JuntosSeFazService juntosSeFazService;

    @Mock
    private ClienteAutenticadoService clienteAutenticadoService;

    @Mock
    private PagamentoMapper mapper;

    @InjectMocks
    private PagamentoSandboxService service;

    private static final UUID PAGAMENTO_ID =
            UUID.fromString(
                    "550e8400-e29b-41d4-a716-446655440000"
            );

    private static final Long CODIGO_CLIENTE = 7L;

    private static final Long CODIGO_PEDIDO = 11L;

    private static final String ID_EXTERNO =
            "payments_1234567890";

    private static final BigDecimal VALOR =
            new BigDecimal("150.00");

    private static final Instant DATA =
            Instant.parse("2026-12-04T12:00:00Z");

    private Pagamento pagamento;

    @BeforeEach
    void setUp() {

        pagamento = criarPagamento(
                StatusPagamento.PROCESSANDO
        );

        when(clienteAutenticadoService.obterCodigoCliente())
                .thenReturn(CODIGO_CLIENTE);
    }

    // ========================================
    // OPERACOES VALIDAS
    // ========================================

    @ParameterizedTest
    @EnumSource(AcaoPagamento.class)
    @DisplayName("Deve executar operacao financeira valida")
    void deveExecutarOperacao(
            AcaoPagamento acao
    ) {

        prepararReserva(acao);

        String statusExterno = obterStatusExterno(
                acao
        );

        var gatewayResponse = criarRespostaGateway(
                ID_EXTERNO,
                "payments",
                statusExterno,
                "staging",
                true
        );

        var atualizado = criarPagamento(
                acao.getStatusDestino()
        );

        when(juntosSeFazService.executarAcao(
                ID_EXTERNO,
                acao
        )).thenReturn(gatewayResponse);

        when(juntosSeFazService.converterStatus(
                statusExterno
        )).thenReturn(
                acao.getStatusDestino()
        );

        when(persistenceService.finalizarOperacao(
                PAGAMENTO_ID,
                CODIGO_CLIENTE,
                acao
        )).thenReturn(atualizado);

        when(mapper.toResponse(atualizado))
                .thenReturn(criarResponse(
                        acao.getStatusDestino()
                ));

        var resultado = service.executar(
                PAGAMENTO_ID,
                acao
        );

        assertThat(resultado.status())
                .isEqualTo(
                        acao.getStatusDestino()
                );

        assertThat(resultado.id())
                .isEqualTo(PAGAMENTO_ID);

        var ordem = inOrder(
                persistenceService,
                juntosSeFazService
        );

        ordem.verify(persistenceService)
                .reservarOperacao(
                        PAGAMENTO_ID,
                        CODIGO_CLIENTE,
                        acao
                );

        ordem.verify(juntosSeFazService)
                .executarAcao(
                        ID_EXTERNO,
                        acao
                );

        ordem.verify(persistenceService)
                .finalizarOperacao(
                        PAGAMENTO_ID,
                        CODIGO_CLIENTE,
                        acao
                );

        verify(persistenceService, never())
                .registrarFalha(
                        any(),
                        any(),
                        anyString(),
                        anyString()
                );
    }

    // ========================================
    // IDEMPOTENCIA DAS OPERACOES
    // ========================================

    @ParameterizedTest
    @EnumSource(AcaoPagamento.class)
    @DisplayName("Nao deve repetir operacao ja concluida")
    void deveReutilizarOperacaoConcluida(
            AcaoPagamento acao
    ) {

        pagamento.setStatus(
                acao.getStatusDestino()
        );

        prepararReserva(acao);

        when(mapper.toResponse(pagamento))
                .thenReturn(criarResponse(
                        acao.getStatusDestino()
                ));

        var resultado = service.executar(
                PAGAMENTO_ID,
                acao
        );

        assertThat(resultado.status())
                .isEqualTo(
                        acao.getStatusDestino()
                );

        verifyNoInteractions(juntosSeFazService);

        verify(persistenceService, never())
                .finalizarOperacao(
                        any(),
                        anyLong(),
                        any()
                );
    }

    // ========================================
    // REGRAS DE NEGOCIO
    // ========================================

    @Test
    @DisplayName("Deve rejeitar pagamento de outro cliente")
    void deveRejeitarPagamentoDeOutroCliente() {

        when(persistenceService.reservarOperacao(
                PAGAMENTO_ID,
                CODIGO_CLIENTE,
                AcaoPagamento.APROVAR
        )).thenThrow(
                new RecursoNaoEncontradoException(
                        "Pagamento nao encontrado"
                )
        );

        assertThatThrownBy(() ->
                service.executar(
                        PAGAMENTO_ID,
                        AcaoPagamento.APROVAR
                )
        ).isInstanceOf(
                RecursoNaoEncontradoException.class
        );

        verifyNoInteractions(
                juntosSeFazService,
                mapper
        );
    }

    @Test
    @DisplayName("Deve rejeitar transicao financeira invalida")
    void deveRejeitarOperacaoInvalida() {

        when(persistenceService.reservarOperacao(
                PAGAMENTO_ID,
                CODIGO_CLIENTE,
                AcaoPagamento.CANCELAR
        )).thenThrow(
                new ConflitoException(
                        "Pagamento nao permite esta operacao"
                )
        );

        assertThatThrownBy(() ->
                service.executar(
                        PAGAMENTO_ID,
                        AcaoPagamento.CANCELAR
                )
        ).isInstanceOf(
                ConflitoException.class
        );

        verifyNoInteractions(
                juntosSeFazService,
                mapper
        );
    }

    // ========================================
    // FALHA DE COMUNICACAO
    // ========================================

    @Test
    @DisplayName("Deve registrar falha externa como indeterminada")
    void deveTratarFalhaDoGateway() {

        prepararReserva(AcaoPagamento.APROVAR);

        var exception = mock(
                FeignException.class
        );

        when(exception.status()).thenReturn(503);

        when(juntosSeFazService.executarAcao(
                ID_EXTERNO,
                AcaoPagamento.APROVAR
        )).thenThrow(exception);

        assertThatThrownBy(() ->
                service.executar(
                        PAGAMENTO_ID,
                        AcaoPagamento.APROVAR
                )
        ).isInstanceOf(
                IntegracaoException.class
        );

        verify(persistenceService).registrarFalha(
                eq(PAGAMENTO_ID),
                eq(StatusPagamento.INDETERMINADO),
                eq("GATEWAY_ERROR"),
                anyString()
        );

        verify(persistenceService, never())
                .finalizarOperacao(
                        any(),
                        anyLong(),
                        any()
                );

        verifyNoInteractions(mapper);
    }

    // ========================================
    // VALIDACAO DO CONTRATO EXTERNO
    // ========================================

    @ParameterizedTest
    @ValueSource(strings = {
            "ID",
            "TYPE",
            "ENVIRONMENT",
            "SIMULATED",
            "STATUS"
    })
    @DisplayName("Deve rejeitar resposta externa inconsistente")
    void deveRejeitarRespostaInvalida(
            String campo
    ) {

        prepararReserva(AcaoPagamento.APROVAR);

        String id = ID_EXTERNO;
        String type = "payments";
        String status = "approved";
        String environment = "staging";
        Boolean simulated = true;

        switch (campo) {

            case "ID" ->
                    id = "payments_outro";

            case "TYPE" ->
                    type = "invalid";

            case "ENVIRONMENT" ->
                    environment = "production";

            case "SIMULATED" ->
                    simulated = false;

            case "STATUS" -> {

                status = "declined";

                when(juntosSeFazService.converterStatus(
                        "declined"
                )).thenReturn(
                        StatusPagamento.RECUSADO
                );
            }
        }

        var resposta = criarRespostaGateway(
                id,
                type,
                status,
                environment,
                simulated
        );

        when(juntosSeFazService.executarAcao(
                ID_EXTERNO,
                AcaoPagamento.APROVAR
        )).thenReturn(resposta);

        assertThatThrownBy(() ->
                service.executar(
                        PAGAMENTO_ID,
                        AcaoPagamento.APROVAR
                )
        ).isInstanceOf(
                IntegracaoException.class
        );

        verify(persistenceService).registrarFalha(
                eq(PAGAMENTO_ID),
                eq(StatusPagamento.INDETERMINADO),
                eq("INVALID_RESPONSE"),
                anyString()
        );

        verify(persistenceService, never())
                .finalizarOperacao(
                        any(),
                        anyLong(),
                        any()
                );

        verifyNoInteractions(mapper);
    }

    @Test
    @DisplayName("Deve rejeitar resposta nula do gateway")
    void deveRejeitarRespostaNula() {

        prepararReserva(AcaoPagamento.APROVAR);

        when(juntosSeFazService.executarAcao(
                ID_EXTERNO,
                AcaoPagamento.APROVAR
        )).thenReturn(null);

        assertThatThrownBy(() ->
                service.executar(
                        PAGAMENTO_ID,
                        AcaoPagamento.APROVAR
                )
        ).isInstanceOf(
                IntegracaoException.class
        );

        verify(persistenceService).registrarFalha(
                eq(PAGAMENTO_ID),
                eq(StatusPagamento.INDETERMINADO),
                eq("INVALID_RESPONSE"),
                anyString()
        );

        verify(persistenceService, never())
                .finalizarOperacao(
                        any(),
                        anyLong(),
                        any()
                );
    }

    // ========================================
    // METODOS AUXILIARES
    // ========================================

    private void prepararReserva(
            AcaoPagamento acao
    ) {

        when(persistenceService.reservarOperacao(
                PAGAMENTO_ID,
                CODIGO_CLIENTE,
                acao
        )).thenReturn(pagamento);
    }

    private String obterStatusExterno(
            AcaoPagamento acao
    ) {

        return switch (acao) {

            case APROVAR -> "approved";

            case RECUSAR -> "declined";

            case CANCELAR -> "cancelled";
        };
    }

    private Pagamento criarPagamento(
            StatusPagamento status
    ) {

        var entity = new Pagamento();

        entity.setId(PAGAMENTO_ID);
        entity.setCodigoPedido(CODIGO_PEDIDO);
        entity.setCodigoCliente(CODIGO_CLIENTE);
        entity.setIdExterno(ID_EXTERNO);
        entity.setValor(VALOR);
        entity.setMoeda("BRL");
        entity.setTipoPagamento(TipoPagamento.PIX);
        entity.setProvedor("JUNTOS_SE_FAZ");
        entity.setStatus(status);
        entity.setCriadoEm(DATA);
        entity.setAtualizadoEm(DATA);

        if (status == StatusPagamento.APROVADO) {
            entity.setAprovadoEm(DATA);
        }

        return entity;
    }

    private PagamentoResponse criarResponse(
            StatusPagamento status
    ) {

        return new PagamentoResponse(
                PAGAMENTO_ID,
                CODIGO_PEDIDO,
                VALOR,
                "BRL",
                status,
                TipoPagamento.PIX,
                "JUNTOS_SE_FAZ",
                ID_EXTERNO,
                "SIMULATED_PIX_NOT_PAYABLE",
                DATA,
                DATA,
                status == StatusPagamento.APROVADO
                        ? DATA
                        : null
        );
    }

    private GatewayPagamentoResponse criarRespostaGateway(
            String id,
            String type,
            String status,
            String environment,
            Boolean simulated
    ) {

        return new GatewayPagamentoResponse(
                id,
                type,
                status,
                VALOR,
                "BRL",
                PAGAMENTO_ID.toString(),
                "pix",
                environment,
                simulated,
                DATA,
                "SIMULATED_PIX_NOT_PAYABLE"
        );
    }
}