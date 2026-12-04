package com.miguelsouza.pagamentos.service;

import com.miguelsouza.pagamentos.client.JuntosSeFazClient;
import com.miguelsouza.pagamentos.dtos.GatewayAcaoRequest;
import com.miguelsouza.pagamentos.dtos.GatewayPagamentoRequest;
import com.miguelsouza.pagamentos.dtos.GatewayPagamentoResponse;
import com.miguelsouza.pagamentos.model.Pagamento;
import com.miguelsouza.pagamentos.model.enums.AcaoPagamento;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import com.miguelsouza.pagamentos.model.enums.TipoPagamento;
import feign.FeignException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Integracao com Juntos Se Faz")
class JuntosSeFazServiceTest {

    @Mock
    private JuntosSeFazClient client;

    @InjectMocks
    private JuntosSeFazService service;

    private static final UUID PAGAMENTO_ID =
            UUID.fromString(
                    "550e8400-e29b-41d4-a716-446655440000"
            );

    private static final String ID_EXTERNO =
            "payments_1234567890";

    private static final BigDecimal VALOR =
            new BigDecimal("150.00");

    // ========================================
    // CRIACAO DE PAGAMENTO
    // ========================================

    @Test
    @DisplayName("Deve enviar contrato PIX correto ao provedor")
    void deveCriarPagamentoPix() {

        var pagamento = criarPagamento();

        var response = criarResposta("pending");

        when(client.criarPagamento(
                any(GatewayPagamentoRequest.class)
        )).thenReturn(response);

        var resultado = service.criarPagamento(
                pagamento
        );

        var captor = ArgumentCaptor.forClass(
                GatewayPagamentoRequest.class
        );

        verify(client).criarPagamento(
                captor.capture()
        );

        var request = captor.getValue();

        assertThat(request.amount())
                .isEqualByComparingTo(VALOR);

        assertThat(request.currency())
                .isEqualTo("BRL");

        assertThat(request.reference())
                .isEqualTo(PAGAMENTO_ID.toString());

        assertThat(request.method())
                .isEqualTo("pix");

        assertThat(resultado)
                .isSameAs(response);

        verifyNoMoreInteractions(client);
    }

    // ========================================
    // CONVERSAO DE STATUS
    // ========================================

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "pending, PENDENTE",
            "approved, APROVADO",
            "declined, RECUSADO",
            "cancelled, CANCELADO",
            "failed, ERRO_INTEGRACAO",
            "PENDING, PENDENTE",
            "APPROVED, APROVADO",
            "Declined, RECUSADO",
            "Cancelled, CANCELADO",
            "FAILED, ERRO_INTEGRACAO"
    })
    @DisplayName("Deve converter status do provedor")
    void deveConverterStatus(
            String externo,
            StatusPagamento esperado
    ) {

        var resultado = service.converterStatus(
                externo
        );

        assertThat(resultado)
                .isEqualTo(esperado);

        verifyNoInteractions(client);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            "unknown",
            "processing",
            "invalid",
            " "
    })
    @DisplayName("Deve tratar status desconhecido")
    void deveTratarStatusDesconhecido(
            String status
    ) {

        assertThat(service.converterStatus(status))
                .isEqualTo(
                        StatusPagamento.INDETERMINADO
                );

        verifyNoInteractions(client);
    }

    // ========================================
    // OPERACOES SANDBOX
    // ========================================

    @ParameterizedTest
    @EnumSource(AcaoPagamento.class)
    @DisplayName("Deve encaminhar a operacao correta")
    void deveExecutarAcao(
            AcaoPagamento acao
    ) {

        GatewayPagamentoResponse response;

        switch (acao) {

            case APROVAR -> {

                response = criarResposta("approved");

                when(client.aprovarPagamento(
                        eq(ID_EXTERNO),
                        any(GatewayAcaoRequest.class)
                )).thenReturn(response);
            }

            case RECUSAR -> {

                response = criarResposta("declined");

                when(client.recusarPagamento(
                        eq(ID_EXTERNO),
                        any(GatewayAcaoRequest.class)
                )).thenReturn(response);
            }

            case CANCELAR -> {

                response = criarResposta("cancelled");

                when(client.cancelarPagamento(
                        eq(ID_EXTERNO),
                        any(GatewayAcaoRequest.class)
                )).thenReturn(response);
            }

            default -> throw new IllegalStateException();
        }

        var resultado = service.executarAcao(
                ID_EXTERNO,
                acao
        );

        assertThat(resultado)
                .isSameAs(response);

        var captor = ArgumentCaptor.forClass(
                GatewayAcaoRequest.class
        );

        switch (acao) {

            case APROVAR -> {

                verify(client).aprovarPagamento(
                        eq(ID_EXTERNO),
                        captor.capture()
                );

                assertThat(captor.getValue().reason())
                        .isEqualTo(
                                "Simulacao de aprovacao"
                        );
            }

            case RECUSAR -> {

                verify(client).recusarPagamento(
                        eq(ID_EXTERNO),
                        captor.capture()
                );

                assertThat(captor.getValue().reason())
                        .isEqualTo(
                                "Simulacao de recusa"
                        );
            }

            case CANCELAR -> {

                verify(client).cancelarPagamento(
                        eq(ID_EXTERNO),
                        captor.capture()
                );

                assertThat(captor.getValue().reason())
                        .isEqualTo(
                                "Simulacao de cancelamento"
                        );
            }
        }

        verifyNoMoreInteractions(client);
    }

    // ========================================
    // FALHAS EXTERNAS
    // ========================================

    @Test
    @DisplayName("Deve propagar falha de comunicacao")
    void devePropagarFalhaExterna() {

        var pagamento = criarPagamento();

        var exception = mock(
                FeignException.class
        );

        when(client.criarPagamento(
                any(GatewayPagamentoRequest.class)
        )).thenThrow(exception);

        assertThatThrownBy(() ->
                service.criarPagamento(pagamento)
        ).isSameAs(exception);

        verify(client, times(1))
                .criarPagamento(
                        any(GatewayPagamentoRequest.class)
                );

        verifyNoMoreInteractions(client);
    }

    // ========================================
    // FACTORY METHODS
    // ========================================

    private Pagamento criarPagamento() {

        var pagamento = new Pagamento();

        pagamento.setId(PAGAMENTO_ID);
        pagamento.setValor(VALOR);
        pagamento.setMoeda("BRL");
        pagamento.setTipoPagamento(TipoPagamento.PIX);

        return pagamento;
    }

    private GatewayPagamentoResponse criarResposta(
            String status
    ) {

        return new GatewayPagamentoResponse(
                ID_EXTERNO,
                "payments",
                status,
                VALOR,
                "BRL",
                PAGAMENTO_ID.toString(),
                "pix",
                "staging",
                true,
                Instant.parse("2026-12-04T12:00:00Z"),
                "SIMULATED_PIX_NOT_PAYABLE"
        );
    }
}
