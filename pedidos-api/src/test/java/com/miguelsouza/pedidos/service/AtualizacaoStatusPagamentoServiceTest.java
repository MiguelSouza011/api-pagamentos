package com.miguelsouza.pedidos.service;

import com.miguelsouza.pedidos.exception.EventoInvalidoException;
import com.miguelsouza.pedidos.model.Pedido;
import com.miguelsouza.pedidos.model.enums.StatusPedido;
import com.miguelsouza.pedidos.repository.EventoProcessadoRepository;
import com.miguelsouza.pedidos.repository.PedidoRepository;
import com.miguelsouza.pedidos.subscriber.representation.PagamentoAprovadoEvent;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Confirmacao financeira de pedidos")
class AtualizacaoStatusPagamentoServiceTest {

    @Mock
    private PedidoRepository pedidoRepository;

    @Mock
    private EventoProcessadoRepository eventoRepository;

    @InjectMocks
    private AtualizacaoStatusPagamentoService service;

    private static final UUID EVENTO_ID =
            UUID.fromString(
                    "550e8400-e29b-41d4-a716-446655440000"
            );

    private static final UUID PAGAMENTO_ID =
            UUID.fromString(
                    "550e8400-e29b-41d4-a716-446655440001"
            );

    private static final Long CODIGO_PEDIDO = 11L;

    private static final Long CODIGO_CLIENTE = 7L;

    private static final BigDecimal VALOR =
            new BigDecimal("150.00");

    private static final String EVENT_TYPE =
            "PAGAMENTO_APROVADO";

    private static final Instant APROVADO_EM =
            Instant.parse("2026-12-04T12:00:00Z");

    // ==========================================
    // CONFIRMACAO DE PAGAMENTO
    // ==========================================

    @ParameterizedTest
    @EnumSource(
            value = StatusPedido.class,
            names = {
                    "REALIZADO",
                    "ERRO_PAGAMENTO"
            }
    )
    @DisplayName("Deve confirmar pagamento valido")
    void deveConfirmarPagamento(StatusPedido status) {

        var evento = criarEvento();

        var pedido = criarPedido(status);

        prepararRegistroEvento();

        when(pedidoRepository.buscarParaAtualizacao(
                CODIGO_PEDIDO
        )).thenReturn(Optional.of(pedido));

        service.processarPagamentoAprovado(evento);

        assertThat(pedido.getStatus())
                .isEqualTo(StatusPedido.PAGO);

        assertThat(pedido.getPagamentoId())
                .isEqualTo(PAGAMENTO_ID);

        assertThat(pedido.getTotal())
                .isEqualByComparingTo(VALOR);

        verify(eventoRepository).registrarEvento(
                EVENTO_ID,
                EVENT_TYPE,
                PAGAMENTO_ID,
                CODIGO_PEDIDO
        );

        verify(pedidoRepository)
                .saveAndFlush(pedido);
    }

    // ==========================================
    // ORDEM DE PROCESSAMENTO
    // ==========================================

    @Test
    @DisplayName("Deve registrar Inbox antes de atualizar pedido")
    void deveRespeitarOrdemDeProcessamento() {

        var pedido = criarPedido(
                StatusPedido.REALIZADO
        );

        prepararRegistroEvento();

        when(pedidoRepository.buscarParaAtualizacao(
                CODIGO_PEDIDO
        )).thenReturn(Optional.of(pedido));

        service.processarPagamentoAprovado(
                criarEvento()
        );

        var ordem = inOrder(
                eventoRepository,
                pedidoRepository
        );

        ordem.verify(eventoRepository)
                .registrarEvento(
                        EVENTO_ID,
                        EVENT_TYPE,
                        PAGAMENTO_ID,
                        CODIGO_PEDIDO
                );

        ordem.verify(pedidoRepository)
                .buscarParaAtualizacao(
                        CODIGO_PEDIDO
                );

        ordem.verify(pedidoRepository)
                .saveAndFlush(pedido);
    }

    // ==========================================
    // EVENTO DUPLICADO
    // ==========================================

    @Test
    @DisplayName("Deve ignorar evento ja processado")
    void deveIgnorarEventoDuplicado() {

        when(eventoRepository.registrarEvento(
                EVENTO_ID,
                EVENT_TYPE,
                PAGAMENTO_ID,
                CODIGO_PEDIDO
        )).thenReturn(0);

        service.processarPagamentoAprovado(
                criarEvento()
        );

        verify(eventoRepository)
                .registrarEvento(
                        EVENTO_ID,
                        EVENT_TYPE,
                        PAGAMENTO_ID,
                        CODIGO_PEDIDO
                );

        verifyNoInteractions(pedidoRepository);
    }

    // ==========================================
    // PEDIDO INEXISTENTE
    // ==========================================

    @Test
    @DisplayName("Deve rejeitar pagamento de pedido inexistente")
    void deveRejeitarPedidoInexistente() {

        prepararRegistroEvento();

        when(pedidoRepository.buscarParaAtualizacao(
                CODIGO_PEDIDO
        )).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
                service.processarPagamentoAprovado(
                        criarEvento()
                )
        ).isInstanceOf(EventoInvalidoException.class)
                .hasMessageContaining("Pedido nao encontrado");

        verify(pedidoRepository, never())
                .saveAndFlush(any(Pedido.class));
    }

    // ==========================================
    // SEGURANCA FINANCEIRA
    // ==========================================

    @Test
    @DisplayName("Deve rejeitar cliente divergente")
    void deveRejeitarClienteDivergente() {

        var pedido = criarPedido(
                StatusPedido.REALIZADO
        );

        pedido.setCodigoCliente(999L);

        prepararRegistroEvento();

        when(pedidoRepository.buscarParaAtualizacao(
                CODIGO_PEDIDO
        )).thenReturn(Optional.of(pedido));

        assertThatThrownBy(() ->
                service.processarPagamentoAprovado(
                        criarEvento()
                )
        ).isInstanceOf(EventoInvalidoException.class)
                .hasMessageContaining(
                        "Cliente do pagamento difere"
                );

        assertThat(pedido.getStatus())
                .isEqualTo(StatusPedido.REALIZADO);

        assertThat(pedido.getPagamentoId())
                .isNull();

        verify(pedidoRepository, never())
                .saveAndFlush(any(Pedido.class));
    }

    @ParameterizedTest
    @MethodSource("valoresDivergentes")
    @DisplayName("Deve rejeitar valor financeiro divergente")
    void deveRejeitarValorDivergente(
            BigDecimal valor
    ) {

        var pedido = criarPedido(
                StatusPedido.REALIZADO
        );

        pedido.setTotal(valor);

        prepararRegistroEvento();

        when(pedidoRepository.buscarParaAtualizacao(
                CODIGO_PEDIDO
        )).thenReturn(Optional.of(pedido));

        assertThatThrownBy(() ->
                service.processarPagamentoAprovado(
                        criarEvento()
                )
        ).isInstanceOf(EventoInvalidoException.class)
                .hasMessageContaining(
                        "Valor do pagamento difere"
                );

        assertThat(pedido.getStatus())
                .isEqualTo(StatusPedido.REALIZADO);

        verify(pedidoRepository, never())
                .saveAndFlush(any(Pedido.class));
    }

    static Stream<BigDecimal> valoresDivergentes() {

        return Stream.of(
                new BigDecimal("149.99"),
                new BigDecimal("150.01"),
                new BigDecimal("0.00"),
                new BigDecimal("999.99"),
                null
        );
    }

    @Test
    @DisplayName("Deve aceitar valores iguais com escalas diferentes")
    void deveAceitarEscalasDiferentes() {

        var pedido = criarPedido(
                StatusPedido.REALIZADO
        );

        pedido.setTotal(
                new BigDecimal("150.0000")
        );

        prepararRegistroEvento();

        when(pedidoRepository.buscarParaAtualizacao(
                CODIGO_PEDIDO
        )).thenReturn(Optional.of(pedido));

        service.processarPagamentoAprovado(
                criarEvento()
        );

        assertThat(pedido.getStatus())
                .isEqualTo(StatusPedido.PAGO);

        verify(pedidoRepository)
                .saveAndFlush(pedido);
    }

    // ==========================================
    // PAGAMENTO JA CONFIRMADO
    // ==========================================

    @ParameterizedTest
    @EnumSource(
            value = StatusPedido.class,
            names = {
                    "PAGO",
                    "FATURADO",
                    "PREPARANDO_ENVIO",
                    "ENVIADO"
            }
    )
    @DisplayName("Nao deve alterar pedido ja confirmado")
    void naoDeveAlterarPedidoConfirmado(
            StatusPedido status
    ) {

        var pedido = criarPedido(status);

        pedido.setPagamentoId(PAGAMENTO_ID);

        prepararRegistroEvento();

        when(pedidoRepository.buscarParaAtualizacao(
                CODIGO_PEDIDO
        )).thenReturn(Optional.of(pedido));

        service.processarPagamentoAprovado(
                criarEvento()
        );

        assertThat(pedido.getStatus())
                .isEqualTo(status);

        assertThat(pedido.getPagamentoId())
                .isEqualTo(PAGAMENTO_ID);

        verify(pedidoRepository, never())
                .saveAndFlush(any(Pedido.class));
    }

    // ==========================================
    // PAGAMENTO DIFERENTE
    // ==========================================

    @Test
    @DisplayName("Deve impedir segundo pagamento associado")
    void deveImpedirPagamentoDiferente() {

        var pedido = criarPedido(
                StatusPedido.PAGO
        );

        UUID pagamentoAnterior =
                UUID.randomUUID();

        pedido.setPagamentoId(
                pagamentoAnterior
        );

        prepararRegistroEvento();

        when(pedidoRepository.buscarParaAtualizacao(
                CODIGO_PEDIDO
        )).thenReturn(Optional.of(pedido));

        assertThatThrownBy(() ->
                service.processarPagamentoAprovado(
                        criarEvento()
                )
        ).isInstanceOf(EventoInvalidoException.class)
                .hasMessageContaining(
                        "Pedido possui pagamento diferente"
                );

        assertThat(pedido.getPagamentoId())
                .isEqualTo(pagamentoAnterior);

        verify(pedidoRepository, never())
                .saveAndFlush(any(Pedido.class));
    }

    @Test
    @DisplayName("Deve rejeitar pagamento associado em estado inconsistente")
    void deveRejeitarEstadoInconsistente() {

        var pedido = criarPedido(
                StatusPedido.REALIZADO
        );

        pedido.setPagamentoId(PAGAMENTO_ID);

        prepararRegistroEvento();

        when(pedidoRepository.buscarParaAtualizacao(
                CODIGO_PEDIDO
        )).thenReturn(Optional.of(pedido));

        assertThatThrownBy(() ->
                service.processarPagamentoAprovado(
                        criarEvento()
                )
        ).isInstanceOf(EventoInvalidoException.class)
                .hasMessageContaining("estado inconsistente");

        verify(pedidoRepository, never())
                .saveAndFlush(any(Pedido.class));
    }

    // ==========================================
    // STATUS INVALIDOS
    // ==========================================

    @ParameterizedTest
    @EnumSource(
            value = StatusPedido.class,
            names = {
                    "PAGO",
                    "FATURADO",
                    "PREPARANDO_ENVIO",
                    "ENVIADO"
            }
    )
    @DisplayName("Deve rejeitar status sem pagamento associado")
    void deveRejeitarStatusInvalido(
            StatusPedido status
    ) {

        var pedido = criarPedido(status);

        prepararRegistroEvento();

        when(pedidoRepository.buscarParaAtualizacao(
                CODIGO_PEDIDO
        )).thenReturn(Optional.of(pedido));

        assertThatThrownBy(() ->
                service.processarPagamentoAprovado(
                        criarEvento()
                )
        ).isInstanceOf(EventoInvalidoException.class)
                .hasMessageContaining(
                        "Status do pedido nao permite"
                );

        verify(pedidoRepository, never())
                .saveAndFlush(any(Pedido.class));
    }

    // ==========================================
    // VALIDACAO DO CONTRATO DO EVENTO
    // ==========================================

    @ParameterizedTest
    @MethodSource("eventosInvalidos")
    @DisplayName("Deve rejeitar evento invalido antes da persistencia")
    void deveRejeitarEventoInvalido(
            PagamentoAprovadoEvent evento
    ) {

        assertThatThrownBy(() ->
                service.processarPagamentoAprovado(
                        evento
                )
        ).isInstanceOf(
                EventoInvalidoException.class
        );

        verifyNoInteractions(
                eventoRepository,
                pedidoRepository
        );
    }

    static Stream<PagamentoAprovadoEvent> eventosInvalidos() {

        return Stream.of(

                null,

                // Event ID ausente
                new PagamentoAprovadoEvent(
                        null, 1, PAGAMENTO_ID,
                        11L, 7L, VALOR,
                        "BRL", "PIX", "JUNTOS_SE_FAZ",
                        APROVADO_EM
                ),

                // Versao incompatível
                new PagamentoAprovadoEvent(
                        EVENTO_ID, 2, PAGAMENTO_ID,
                        11L, 7L, VALOR,
                        "BRL", "PIX", "JUNTOS_SE_FAZ",
                        APROVADO_EM
                ),

                // Versao ausente
                new PagamentoAprovadoEvent(
                        EVENTO_ID, null, PAGAMENTO_ID,
                        11L, 7L, VALOR,
                        "BRL", "PIX", "JUNTOS_SE_FAZ",
                        APROVADO_EM
                ),

                // Pagamento ausente
                new PagamentoAprovadoEvent(
                        EVENTO_ID, 1, null,
                        11L, 7L, VALOR,
                        "BRL", "PIX", "JUNTOS_SE_FAZ",
                        APROVADO_EM
                ),

                // Pedido invalido
                new PagamentoAprovadoEvent(
                        EVENTO_ID, 1, PAGAMENTO_ID,
                        0L, 7L, VALOR,
                        "BRL", "PIX", "JUNTOS_SE_FAZ",
                        APROVADO_EM
                ),

                // Cliente invalido
                new PagamentoAprovadoEvent(
                        EVENTO_ID, 1, PAGAMENTO_ID,
                        11L, -1L, VALOR,
                        "BRL", "PIX", "JUNTOS_SE_FAZ",
                        APROVADO_EM
                ),

                // Valor ausente
                new PagamentoAprovadoEvent(
                        EVENTO_ID, 1, PAGAMENTO_ID,
                        11L, 7L, null,
                        "BRL", "PIX", "JUNTOS_SE_FAZ",
                        APROVADO_EM
                ),

                // Valor negativo
                new PagamentoAprovadoEvent(
                        EVENTO_ID, 1, PAGAMENTO_ID,
                        11L, 7L,
                        new BigDecimal("-150.00"),
                        "BRL", "PIX", "JUNTOS_SE_FAZ",
                        APROVADO_EM
                ),

                // Moeda invalida
                new PagamentoAprovadoEvent(
                        EVENTO_ID, 1, PAGAMENTO_ID,
                        11L, 7L, VALOR,
                        "USD", "PIX", "JUNTOS_SE_FAZ",
                        APROVADO_EM
                ),

                // Tipo invalido
                new PagamentoAprovadoEvent(
                        EVENTO_ID, 1, PAGAMENTO_ID,
                        11L, 7L, VALOR,
                        "BRL", "CARTAO", "JUNTOS_SE_FAZ",
                        APROVADO_EM
                ),

                // Provedor invalido
                new PagamentoAprovadoEvent(
                        EVENTO_ID, 1, PAGAMENTO_ID,
                        11L, 7L, VALOR,
                        "BRL", "PIX", "DESCONHECIDO",
                        APROVADO_EM
                ),

                // Data de aprovacao ausente
                new PagamentoAprovadoEvent(
                        EVENTO_ID, 1, PAGAMENTO_ID,
                        11L, 7L, VALOR,
                        "BRL", "PIX", "JUNTOS_SE_FAZ",
                        null
                )
        );
    }

    // ==========================================
    // FALHA DE PERSISTENCIA
    // ==========================================

    @Test
    @DisplayName("Deve propagar falha de persistencia")
    void devePropagarFalhaDePersistencia() {

        var pedido = criarPedido(
                StatusPedido.REALIZADO
        );

        prepararRegistroEvento();

        when(pedidoRepository.buscarParaAtualizacao(
                CODIGO_PEDIDO
        )).thenReturn(Optional.of(pedido));

        when(pedidoRepository.saveAndFlush(pedido))
                .thenThrow(
                        new IllegalStateException(
                                "Falha de persistencia"
                        )
                );

        assertThatThrownBy(() ->
                service.processarPagamentoAprovado(
                        criarEvento()
                )
        ).isInstanceOf(IllegalStateException.class)
                .hasMessage("Falha de persistencia");
    }

    // ==========================================
    // FACTORY METHODS
    // ==========================================

    private void prepararRegistroEvento() {

        when(eventoRepository.registrarEvento(
                EVENTO_ID,
                EVENT_TYPE,
                PAGAMENTO_ID,
                CODIGO_PEDIDO
        )).thenReturn(1);
    }

    private Pedido criarPedido(StatusPedido status) {

        var pedido = new Pedido();

        pedido.setCodigo(CODIGO_PEDIDO);
        pedido.setCodigoCliente(CODIGO_CLIENTE);
        pedido.setTotal(VALOR);
        pedido.setStatus(status);
        pedido.setDataPedido(LocalDateTime.now());

        return pedido;
    }

    private PagamentoAprovadoEvent criarEvento() {

        return new PagamentoAprovadoEvent(
                EVENTO_ID,
                1,
                PAGAMENTO_ID,
                CODIGO_PEDIDO,
                CODIGO_CLIENTE,
                VALOR,
                "BRL",
                "PIX",
                "JUNTOS_SE_FAZ",
                APROVADO_EM
        );
    }
}