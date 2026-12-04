package com.miguelsouza.pagamentos.validator;

import com.miguelsouza.pagamentos.exception.ConflitoException;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Stream;

import static com.miguelsouza.pagamentos.model.enums.StatusPagamento.*;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("Validador de transicoes de pagamento")
class StatusPagamentoValidatorTest {

    private final StatusPagamentoValidator validator =
            new StatusPagamentoValidator();

    private record Transicao(
            StatusPagamento atual,
            StatusPagamento novo
    ) {}

    private static final Set<Transicao> PERMITIDAS = Set.of(

            new Transicao(CRIADO, PROCESSANDO),

            new Transicao(PROCESSANDO, PENDENTE),

            new Transicao(PROCESSANDO, APROVADO),

            new Transicao(PROCESSANDO, RECUSADO),

            new Transicao(PROCESSANDO, CANCELADO),

            new Transicao(PROCESSANDO, ERRO_INTEGRACAO),

            new Transicao(PROCESSANDO, INDETERMINADO),

            new Transicao(PENDENTE, PROCESSANDO)
    );

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("transicoesPermitidas")
    @DisplayName("Deve aceitar transicoes validas")
    void deveAceitarTransicaoValida(
            StatusPagamento atual,
            StatusPagamento novo
    ) {

        assertThatCode(() ->
                validator.validarTransicao(atual, novo)
        ).doesNotThrowAnyException();
    }

    @ParameterizedTest(name = "{0} -> {1}")
    @MethodSource("transicoesProibidas")
    @DisplayName("Deve rejeitar transicoes invalidas")
    void deveRejeitarTransicaoInvalida(
            StatusPagamento atual,
            StatusPagamento novo
    ) {

        assertThatThrownBy(() ->
                validator.validarTransicao(atual, novo)
        )
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining(
                        "Transicao de pagamento invalida"
                );
    }

    @ParameterizedTest(name = "{0}")
    @EnumSource(StatusPagamento.class)
    @DisplayName("Deve aceitar permanencia no mesmo estado")
    void deveAceitarMesmoStatus(StatusPagamento status) {

        assertThatCode(() ->
                validator.validarTransicao(status, status)
        ).doesNotThrowAnyException();
    }

    static Stream<Arguments> transicoesPermitidas() {

        return PERMITIDAS.stream()
                .map(transicao -> Arguments.of(
                        transicao.atual(),
                        transicao.novo()
                ));
    }

    static Stream<Arguments> transicoesProibidas() {

        return Arrays.stream(StatusPagamento.values())
                .flatMap(atual ->
                        Arrays.stream(StatusPagamento.values())
                                .filter(novo -> atual != novo)
                                .filter(novo -> !PERMITIDAS.contains(
                                        new Transicao(atual, novo)
                                ))
                                .map(novo -> Arguments.of(
                                        atual,
                                        novo
                                ))
                );
    }
}
