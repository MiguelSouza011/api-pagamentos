package com.miguelsouza.pagamentos.validator;

import com.miguelsouza.pagamentos.client.representation.PedidoRepresentation;
import com.miguelsouza.pagamentos.exception.ConflitoException;
import com.miguelsouza.pagamentos.exception.IntegracaoException;
import com.miguelsouza.pagamentos.exception.RecursoNaoEncontradoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Validacao das regras de pagamento")
class PagamentoValidatorTest {

    private static final Long CODIGO_PEDIDO = 11L;

    private static final Long CODIGO_CLIENTE = 7L;

    private static final BigDecimal VALOR_VALIDO =
            new BigDecimal("150.00");

    private final PagamentoValidator validator =
            new PagamentoValidator();

    // ========================================
    // PEDIDOS VALIDOS
    // ========================================

    @ParameterizedTest
    @ValueSource(strings = {
            "REALIZADO",
            "ERRO_PAGAMENTO"
    })
    @DisplayName("Deve aceitar pedido disponivel para pagamento")
    void deveAceitarPedidoValido(String status) {

        var pedido = criarPedido(
                CODIGO_CLIENTE,
                VALOR_VALIDO,
                status
        );

        assertThatCode(() ->
                validator.validarPedido(
                        pedido,
                        CODIGO_CLIENTE
                )
        ).doesNotThrowAnyException();
    }

    // ========================================
    // PROPRIEDADE DO PEDIDO
    // ========================================

    @Test
    @DisplayName("Deve rejeitar pedido inexistente")
    void deveRejeitarPedidoInexistente() {

        assertThatThrownBy(() ->
                validator.validarPedido(
                        null,
                        CODIGO_CLIENTE
                )
        ).isInstanceOf(
                RecursoNaoEncontradoException.class
        );
    }

    @Test
    @DisplayName("Deve rejeitar pedido de outro cliente")
    void deveRejeitarPedidoDeOutroCliente() {

        var pedido = criarPedido(
                99L,
                VALOR_VALIDO,
                "REALIZADO"
        );

        assertThatThrownBy(() ->
                validator.validarPedido(
                        pedido,
                        CODIGO_CLIENTE
                )
        ).isInstanceOf(
                RecursoNaoEncontradoException.class
        );
    }

    @Test
    @DisplayName("Deve rejeitar pedido sem proprietario")
    void deveRejeitarPedidoSemProprietario() {

        var pedido = criarPedido(
                null,
                VALOR_VALIDO,
                "REALIZADO"
        );

        assertThatThrownBy(() ->
                validator.validarPedido(
                        pedido,
                        CODIGO_CLIENTE
                )
        ).isInstanceOf(
                RecursoNaoEncontradoException.class
        );
    }

    // ========================================
    // STATUS INVALIDOS
    // ========================================

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {
            "PAGO",
            "FATURADO",
            "ENVIADO",
            "PREPARANDO_ENVIO",
            "CANCELADO",
            "DESCONHECIDO",
            ""
    })
    @DisplayName("Deve rejeitar pedido indisponivel")
    void deveRejeitarStatusInvalido(String status) {

        var pedido = criarPedido(
                CODIGO_CLIENTE,
                VALOR_VALIDO,
                status
        );

        assertThatThrownBy(() ->
                validator.validarPedido(
                        pedido,
                        CODIGO_CLIENTE
                )
        ).isInstanceOf(
                ConflitoException.class
        );
    }

    // ========================================
    // VALIDACAO FINANCEIRA
    // ========================================

    @ParameterizedTest
    @ValueSource(strings = {
            "0.00",
            "-0.01",
            "-150.00"
    })
    @DisplayName("Deve rejeitar valor menor ou igual a zero")
    void deveRejeitarValorInvalido(String valor) {

        var pedido = criarPedido(
                CODIGO_CLIENTE,
                new BigDecimal(valor),
                "REALIZADO"
        );

        assertThatThrownBy(() ->
                validator.validarPedido(
                        pedido,
                        CODIGO_CLIENTE
                )
        ).isInstanceOf(
                IntegracaoException.class
        );
    }

    @Test
    @DisplayName("Deve rejeitar pedido sem valor")
    void deveRejeitarValorNulo() {

        var pedido = criarPedido(
                CODIGO_CLIENTE,
                null,
                "REALIZADO"
        );

        assertThatThrownBy(() ->
                validator.validarPedido(
                        pedido,
                        CODIGO_CLIENTE
                )
        ).isInstanceOf(
                IntegracaoException.class
        );
    }

    @Test
    @DisplayName("Deve aceitar valor positivo de um centavo")
    void deveAceitarValorMinimoPositivo() {

        var pedido = criarPedido(
                CODIGO_CLIENTE,
                new BigDecimal("0.01"),
                "REALIZADO"
        );

        assertThatCode(() ->
                validator.validarPedido(
                        pedido,
                        CODIGO_CLIENTE
                )
        ).doesNotThrowAnyException();
    }

    // ========================================
    // FACTORY METHOD
    // ========================================

    private PedidoRepresentation criarPedido(
            Long codigoCliente,
            BigDecimal valor,
            String status
    ) {

        return new PedidoRepresentation(
                CODIGO_PEDIDO,
                codigoCliente,
                valor,
                status
        );
    }
}
