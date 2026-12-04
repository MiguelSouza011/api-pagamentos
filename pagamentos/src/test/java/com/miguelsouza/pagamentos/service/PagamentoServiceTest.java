package com.miguelsouza.pagamentos.service;

import com.miguelsouza.pagamentos.client.PedidosClient;
import com.miguelsouza.pagamentos.client.representation.PedidoRepresentation;
import com.miguelsouza.pagamentos.dtos.CriarPagamentoRequest;
import com.miguelsouza.pagamentos.dtos.GatewayPagamentoResponse;
import com.miguelsouza.pagamentos.dtos.PagamentoResponse;
import com.miguelsouza.pagamentos.exception.ConflitoException;
import com.miguelsouza.pagamentos.exception.IntegracaoException;
import com.miguelsouza.pagamentos.exception.RecursoNaoEncontradoException;
import com.miguelsouza.pagamentos.mapper.PagamentoMapper;
import com.miguelsouza.pagamentos.model.Pagamento;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import com.miguelsouza.pagamentos.model.enums.TipoPagamento;
import com.miguelsouza.pagamentos.repository.PagamentoRepository;
import com.miguelsouza.pagamentos.validator.PagamentoValidator;
import feign.FeignException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Servico de pagamentos")
class PagamentoServiceTest {

    @Mock
    private PagamentoRepository repository;

    @Mock
    private PagamentoMapper mapper;

    @Mock
    private PedidosClient pedidosClient;

    @Mock
    private JuntosSeFazService juntosSeFazService;

    @Mock
    private PagamentoPersistenceService persistenceService;

    private PagamentoService service;

    private static final UUID PAGAMENTO_ID =
            UUID.fromString(
                    "550e8400-e29b-41d4-a716-446655440000"
            );

    private static final Long CODIGO_PEDIDO = 11L;

    private static final Long CODIGO_CLIENTE = 7L;

    private static final String CHAVE_IDEMPOTENCIA =
            "pagamento-pedido-11";

    private static final BigDecimal VALOR =
            new BigDecimal("150.00");

    private static final Instant DATA =
            Instant.parse("2026-12-04T12:00:00Z");

    private CriarPagamentoRequest request;

    private PedidoRepresentation pedido;

    private Pagamento pagamento;

    @BeforeEach
    void setUp() {

        service = new PagamentoService(
                repository,
                mapper,
                new PagamentoValidator(),
                pedidosClient,
                juntosSeFazService,
                persistenceService
        );

        request = new CriarPagamentoRequest(
                CODIGO_PEDIDO,
                TipoPagamento.PIX
        );

        pedido = new PedidoRepresentation(
                CODIGO_PEDIDO,
                CODIGO_CLIENTE,
                VALOR,
                "REALIZADO"
        );

        pagamento = criarPagamento(
                StatusPagamento.PROCESSANDO
        );
    }

    // ========================================
    // CRIACAO DE PAGAMENTO
    // ========================================

    @Test
    @DisplayName("Deve criar pagamento PIX com sucesso")
    void deveCriarPagamentoComSucesso() {

        prepararNovoPagamento();

        var gatewayResponse = criarRespostaGateway(
                "pending",
                VALOR
        );

        var atualizado = criarPagamento(
                StatusPagamento.PENDENTE
        );

        var response = criarResponse(
                StatusPagamento.PENDENTE
        );

        when(juntosSeFazService.criarPagamento(pagamento))
                .thenReturn(gatewayResponse);

        when(juntosSeFazService.converterStatus("pending"))
                .thenReturn(StatusPagamento.PENDENTE);

        when(persistenceService.atualizarResposta(
                PAGAMENTO_ID,
                gatewayResponse,
                StatusPagamento.PENDENTE
        )).thenReturn(atualizado);

        when(mapper.toResponse(atualizado))
                .thenReturn(response);

        var resultado = service.criarPagamento(
                request,
                CODIGO_CLIENTE,
                CHAVE_IDEMPOTENCIA
        );

        assertThat(resultado.id())
                .isEqualTo(PAGAMENTO_ID);

        assertThat(resultado.status())
                .isEqualTo(StatusPagamento.PENDENTE);

        assertThat(resultado.valor())
                .isEqualByComparingTo(VALOR);

        assertThat(resultado.tipoPagamento())
                .isEqualTo(TipoPagamento.PIX);

        var ordem = inOrder(
                persistenceService,
                juntosSeFazService
        );

        ordem.verify(persistenceService).registrar(
                eq(request),
                eq(pedido),
                eq(CHAVE_IDEMPOTENCIA),
                matches("[a-f0-9]{64}")
        );

        ordem.verify(juntosSeFazService)
                .criarPagamento(pagamento);

        ordem.verify(persistenceService)
                .atualizarResposta(
                        PAGAMENTO_ID,
                        gatewayResponse,
                        StatusPagamento.PENDENTE
                );

        verify(juntosSeFazService, times(1))
                .criarPagamento(pagamento);
    }

    // ========================================
    // IDEMPOTENCIA
    // ========================================

    @Test
    @DisplayName("Deve reutilizar pagamento com mesma chave e dados")
    void deveReutilizarPagamentoExistente() throws Exception {

        pagamento.setStatus(StatusPagamento.PENDENTE);

        pagamento.setHashRequisicao(
                gerarHash(CODIGO_CLIENTE, CODIGO_PEDIDO)
        );

        var response = criarResponse(
                StatusPagamento.PENDENTE
        );

        when(repository.findByChaveIdempotencia(
                CHAVE_IDEMPOTENCIA
        )).thenReturn(Optional.of(pagamento));

        when(mapper.toResponse(pagamento))
                .thenReturn(response);

        var resultado = service.criarPagamento(
                request,
                CODIGO_CLIENTE,
                CHAVE_IDEMPOTENCIA
        );

        assertThat(resultado).isEqualTo(response);

        verifyNoInteractions(
                pedidosClient,
                juntosSeFazService,
                persistenceService
        );
    }

    @Test
    @DisplayName("Deve rejeitar mesma chave para outro pedido")
    void deveRejeitarChaveComDadosDiferentes()
            throws Exception {

        pagamento.setHashRequisicao(
                gerarHash(CODIGO_CLIENTE, 99L)
        );

        when(repository.findByChaveIdempotencia(
                CHAVE_IDEMPOTENCIA
        )).thenReturn(Optional.of(pagamento));

        assertThatThrownBy(() ->
                service.criarPagamento(
                        request,
                        CODIGO_CLIENTE,
                        CHAVE_IDEMPOTENCIA
                )
        ).isInstanceOf(ConflitoException.class);

        verifyNoInteractions(
                pedidosClient,
                juntosSeFazService,
                persistenceService,
                mapper
        );
    }

    @Test
    @DisplayName("Deve impedir reutilizacao de chave de outro cliente")
    void deveRejeitarChaveDeOutroCliente() {

        pagamento.setCodigoCliente(99L);

        when(repository.findByChaveIdempotencia(
                CHAVE_IDEMPOTENCIA
        )).thenReturn(Optional.of(pagamento));

        assertThatThrownBy(() ->
                service.criarPagamento(
                        request,
                        CODIGO_CLIENTE,
                        CHAVE_IDEMPOTENCIA
                )
        ).isInstanceOf(ConflitoException.class);

        verifyNoInteractions(
                pedidosClient,
                juntosSeFazService,
                persistenceService,
                mapper
        );
    }

    @Test
    @DisplayName("Deve bloquear novo pagamento quando existe um ativo")
    void deveBloquearPagamentoDuplicado() {

        prepararConsultaPedido();

        when(repository.existsByCodigoPedidoAndStatusIn(
                eq(CODIGO_PEDIDO),
                anyList()
        )).thenReturn(true);

        assertThatThrownBy(() ->
                service.criarPagamento(
                        request,
                        CODIGO_CLIENTE,
                        CHAVE_IDEMPOTENCIA
                )
        ).isInstanceOf(ConflitoException.class);

        verifyNoInteractions(
                juntosSeFazService,
                persistenceService,
                mapper
        );
    }

    // ========================================
    // CONCORRENCIA
    // ========================================

    @Test
    @DisplayName("Deve reutilizar pagamento apos conflito de chave")
    void deveTratarConflitoConcorrente()
            throws Exception {

        pagamento.setHashRequisicao(
                gerarHash(CODIGO_CLIENTE, CODIGO_PEDIDO)
        );

        when(repository.findByChaveIdempotencia(
                CHAVE_IDEMPOTENCIA
        )).thenReturn(
                Optional.empty(),
                Optional.of(pagamento)
        );

        when(pedidosClient.consultarPedido(CODIGO_PEDIDO))
                .thenReturn(pedido);

        when(repository.existsByCodigoPedidoAndStatusIn(
                eq(CODIGO_PEDIDO),
                anyList()
        )).thenReturn(false);

        when(persistenceService.registrar(
                eq(request),
                eq(pedido),
                eq(CHAVE_IDEMPOTENCIA),
                anyString()
        )).thenThrow(
                new DataIntegrityViolationException(
                        "Chave duplicada"
                )
        );

        var response = criarResponse(
                StatusPagamento.PROCESSANDO
        );

        when(mapper.toResponse(pagamento))
                .thenReturn(response);

        var resultado = service.criarPagamento(
                request,
                CODIGO_CLIENTE,
                CHAVE_IDEMPOTENCIA
        );

        assertThat(resultado.id())
                .isEqualTo(PAGAMENTO_ID);

        verify(repository, times(2))
                .findByChaveIdempotencia(
                        CHAVE_IDEMPOTENCIA
                );

        verifyNoInteractions(juntosSeFazService);
    }

    @Test
    @DisplayName("Deve bloquear pagamento ativo criado concorrentemente")
    void deveBloquearPagamentoAtivoConcorrente() {

        prepararConsultaPedido();

        when(repository.existsByCodigoPedidoAndStatusIn(
                eq(CODIGO_PEDIDO),
                anyList()
        )).thenReturn(false, true);

        when(persistenceService.registrar(
                eq(request),
                eq(pedido),
                eq(CHAVE_IDEMPOTENCIA),
                anyString()
        )).thenThrow(
                new DataIntegrityViolationException(
                        "Pagamento ativo duplicado"
                )
        );

        assertThatThrownBy(() ->
                service.criarPagamento(
                        request,
                        CODIGO_CLIENTE,
                        CHAVE_IDEMPOTENCIA
                )
        ).isInstanceOf(ConflitoException.class);

        verifyNoInteractions(juntosSeFazService);
    }

    // ========================================
    // VALIDACAO DE PEDIDOS
    // ========================================

    @Test
    @DisplayName("Deve impedir pagamento de pedido de outro cliente")
    void deveRejeitarPedidoDeOutroCliente() {

        pedido = new PedidoRepresentation(
                CODIGO_PEDIDO,
                99L,
                VALOR,
                "REALIZADO"
        );

        prepararConsultaPedido();

        assertThatThrownBy(() ->
                service.criarPagamento(
                        request,
                        CODIGO_CLIENTE,
                        CHAVE_IDEMPOTENCIA
                )
        ).isInstanceOf(
                RecursoNaoEncontradoException.class
        );

        verifyNoInteractions(
                persistenceService,
                juntosSeFazService
        );
    }

    @Test
    @DisplayName("Deve rejeitar identificador de pedido inconsistente")
    void deveRejeitarPedidoInconsistente() {

        pedido = new PedidoRepresentation(
                99L,
                CODIGO_CLIENTE,
                VALOR,
                "REALIZADO"
        );

        prepararConsultaPedido();

        assertThatThrownBy(() ->
                service.criarPagamento(
                        request,
                        CODIGO_CLIENTE,
                        CHAVE_IDEMPOTENCIA
                )
        ).isInstanceOf(IntegracaoException.class);

        verifyNoInteractions(
                persistenceService,
                juntosSeFazService
        );
    }

    // ========================================
    // FALHAS DE INTEGRACAO
    // ========================================

    @Test
    @DisplayName("Deve registrar resultado indeterminado em falha externa")
    void deveTratarFalhaDoProvedor() {

        prepararNovoPagamento();

        FeignException exception =
                mock(FeignException.class);

        when(exception.status()).thenReturn(503);

        when(juntosSeFazService.criarPagamento(pagamento))
                .thenThrow(exception);

        var atualizado = criarPagamento(
                StatusPagamento.INDETERMINADO
        );

        when(persistenceService.registrarFalha(
                eq(PAGAMENTO_ID),
                eq(StatusPagamento.INDETERMINADO),
                eq("GATEWAY_ERROR"),
                anyString()
        )).thenReturn(atualizado);

        when(mapper.toResponse(atualizado))
                .thenReturn(criarResponse(
                        StatusPagamento.INDETERMINADO
                ));

        var resultado = service.criarPagamento(
                request,
                CODIGO_CLIENTE,
                CHAVE_IDEMPOTENCIA
        );

        assertThat(resultado.status())
                .isEqualTo(StatusPagamento.INDETERMINADO);

        verify(juntosSeFazService, times(1))
                .criarPagamento(pagamento);

        verify(persistenceService, never())
                .atualizarResposta(
                        any(),
                        any(),
                        any()
                );
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "0.00",
            "149.99",
            "150.01",
            "999.00"
    })
    @DisplayName("Deve rejeitar valor divergente do provedor")
    void deveRejeitarValorDivergente(String valor) {

        prepararNovoPagamento();

        var gatewayResponse = criarRespostaGateway(
                "pending",
                new BigDecimal(valor)
        );

        when(juntosSeFazService.criarPagamento(pagamento))
                .thenReturn(gatewayResponse);

        prepararRespostaIndeterminada();

        var resultado = service.criarPagamento(
                request,
                CODIGO_CLIENTE,
                CHAVE_IDEMPOTENCIA
        );

        assertThat(resultado.status())
                .isEqualTo(StatusPagamento.INDETERMINADO);

        verify(juntosSeFazService, never())
                .converterStatus(anyString());

        verify(persistenceService, never())
                .atualizarResposta(any(), any(), any());
    }

    @Test
    @DisplayName("Deve tratar resposta nula do provedor")
    void deveTratarRespostaNula() {

        prepararNovoPagamento();

        when(juntosSeFazService.criarPagamento(pagamento))
                .thenReturn(null);

        prepararRespostaIndeterminada();

        var resultado = service.criarPagamento(
                request,
                CODIGO_CLIENTE,
                CHAVE_IDEMPOTENCIA
        );

        assertThat(resultado.status())
                .isEqualTo(StatusPagamento.INDETERMINADO);
    }

    @Test
    @DisplayName("Deve tratar falha generica como indeterminada")
    void deveTratarStatusFailed() {

        prepararNovoPagamento();

        var gatewayResponse = criarRespostaGateway(
                "failed",
                VALOR
        );

        var atualizado = criarPagamento(
                StatusPagamento.INDETERMINADO
        );

        when(juntosSeFazService.criarPagamento(pagamento))
                .thenReturn(gatewayResponse);

        when(juntosSeFazService.converterStatus("failed"))
                .thenReturn(StatusPagamento.ERRO_INTEGRACAO);

        when(persistenceService.atualizarResposta(
                PAGAMENTO_ID,
                gatewayResponse,
                StatusPagamento.INDETERMINADO
        )).thenReturn(atualizado);

        when(mapper.toResponse(atualizado))
                .thenReturn(criarResponse(
                        StatusPagamento.INDETERMINADO
                ));

        var resultado = service.criarPagamento(
                request,
                CODIGO_CLIENTE,
                CHAVE_IDEMPOTENCIA
        );

        assertThat(resultado.status())
                .isEqualTo(StatusPagamento.INDETERMINADO);
    }

    // ========================================
    // CONSULTA DE PAGAMENTOS
    // ========================================

    @Test
    @DisplayName("Deve consultar pagamento do cliente autenticado")
    void deveConsultarPagamento() {

        when(repository.findByIdAndCodigoCliente(
                PAGAMENTO_ID,
                CODIGO_CLIENTE
        )).thenReturn(Optional.of(pagamento));

        var response = criarResponse(
                StatusPagamento.PROCESSANDO
        );

        when(mapper.toResponse(pagamento))
                .thenReturn(response);

        var resultado = service.consultarPagamento(
                PAGAMENTO_ID,
                CODIGO_CLIENTE
        );

        assertThat(resultado).isEqualTo(response);

        verifyNoInteractions(
                juntosSeFazService,
                persistenceService,
                pedidosClient
        );
    }

    @Test
    @DisplayName("Deve rejeitar pagamento inexistente ou de outro cliente")
    void deveRejeitarConsultaNaoAutorizada() {

        when(repository.findByIdAndCodigoCliente(
                PAGAMENTO_ID,
                CODIGO_CLIENTE
        )).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                service.consultarPagamento(
                        PAGAMENTO_ID,
                        CODIGO_CLIENTE
                )
        ).isInstanceOf(
                RecursoNaoEncontradoException.class
        );

        verifyNoInteractions(mapper);
    }

    // ========================================
    // METODOS AUXILIARES
    // ========================================

    private void prepararConsultaPedido() {

        when(repository.findByChaveIdempotencia(
                CHAVE_IDEMPOTENCIA
        )).thenReturn(Optional.empty());

        when(pedidosClient.consultarPedido(CODIGO_PEDIDO))
                .thenReturn(pedido);
    }

    private void prepararNovoPagamento() {

        prepararConsultaPedido();

        when(repository.existsByCodigoPedidoAndStatusIn(
                eq(CODIGO_PEDIDO),
                anyList()
        )).thenReturn(false);

        when(persistenceService.registrar(
                eq(request),
                eq(pedido),
                eq(CHAVE_IDEMPOTENCIA),
                anyString()
        )).thenReturn(pagamento);
    }

    private void prepararRespostaIndeterminada() {

        var atualizado = criarPagamento(
                StatusPagamento.INDETERMINADO
        );

        when(persistenceService.registrarFalha(
                eq(PAGAMENTO_ID),
                eq(StatusPagamento.INDETERMINADO),
                eq("INVALID_RESPONSE"),
                anyString()
        )).thenReturn(atualizado);

        when(mapper.toResponse(atualizado))
                .thenReturn(criarResponse(
                        StatusPagamento.INDETERMINADO
                ));
    }

    private Pagamento criarPagamento(
            StatusPagamento status
    ) {

        var entity = new Pagamento();

        entity.setId(PAGAMENTO_ID);
        entity.setCodigoPedido(CODIGO_PEDIDO);
        entity.setCodigoCliente(CODIGO_CLIENTE);
        entity.setValor(VALOR);
        entity.setMoeda("BRL");
        entity.setStatus(status);
        entity.setTipoPagamento(TipoPagamento.PIX);
        entity.setProvedor("JUNTOS_SE_FAZ");
        entity.setChaveIdempotencia(CHAVE_IDEMPOTENCIA);
        entity.setCriadoEm(DATA);
        entity.setAtualizadoEm(DATA);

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
                null,
                null,
                DATA,
                DATA,
                null
        );
    }

    private GatewayPagamentoResponse criarRespostaGateway(
            String status,
            BigDecimal valor
    ) {

        return new GatewayPagamentoResponse(
                "payments_1234567890",
                "payments",
                status,
                valor,
                "BRL",
                PAGAMENTO_ID.toString(),
                "pix",
                "staging",
                true,
                DATA,
                "SIMULATED_PIX_NOT_PAYABLE"
        );
    }

    private String gerarHash(
            Long codigoCliente,
            Long codigoPedido
    ) throws Exception {

        String conteudo = codigoCliente
                + ":" + codigoPedido
                + ":PIX";

        var digest = MessageDigest.getInstance(
                "SHA-256"
        );

        return HexFormat.of().formatHex(
                digest.digest(
                        conteudo.getBytes(
                                StandardCharsets.UTF_8
                        )
                )
        );
    }
}
