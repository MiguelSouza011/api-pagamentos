package com.miguelsouza.pagamentos.controller;

import com.miguelsouza.pagamentos.dtos.PagamentoResponse;
import com.miguelsouza.pagamentos.exception.ConflitoException;
import com.miguelsouza.pagamentos.exception.IntegracaoException;
import com.miguelsouza.pagamentos.exception.RecursoNaoEncontradoException;
import com.miguelsouza.pagamentos.model.enums.AcaoPagamento;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import com.miguelsouza.pagamentos.model.enums.TipoPagamento;
import com.miguelsouza.pagamentos.security.SecurityConfig;
import com.miguelsouza.pagamentos.service.PagamentoSandboxService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(
        controllers = PagamentoSandboxController.class,
        properties = {
                "security.jwt.secret=chave-exclusiva-testes-jwt-hs256-2026",
                "security.jwt.issuer=icompras-test",
                "integrations.juntos-se-faz.sandbox-enabled=true"
        }
)
@Import(SecurityConfig.class)
@DisplayName("Seguranca HTTP das operacoes sandbox")
class PagamentoSandboxControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PagamentoSandboxService service;

    private static final String SECRET =
            "chave-exclusiva-testes-jwt-hs256-2026";

    private static final UUID PAGAMENTO_ID =
            UUID.fromString(
                    "550e8400-e29b-41d4-a716-446655440000"
            );

    // ========================================
    // OPERACOES ADMINISTRATIVAS
    // ========================================

    @ParameterizedTest
    @EnumSource(AcaoPagamento.class)
    @DisplayName("ADMIN deve executar operacao sandbox")
    void devePermitirAdministrador(
            AcaoPagamento acao
    ) throws Exception {

        when(service.executar(
                PAGAMENTO_ID,
                acao
        )).thenReturn(
                criarResponse(
                        acao.getStatusDestino()
                )
        );

        mockMvc.perform(
                        post(
                                "/pagamentos/sandbox/{id}/{acao}",
                                PAGAMENTO_ID,
                                acao.name().toLowerCase(Locale.ROOT)
                        )
                                .header(
                                        "Authorization",
                                        bearer("ADMIN")
                                )
                )
                .andExpect(status().isOk())

                .andExpect(jsonPath("$.status")
                        .value(
                                acao.getStatusDestino().name()
                        ));

        verify(service).executar(
                PAGAMENTO_ID,
                acao
        );
    }

    // ========================================
    // AUTORIZACAO
    // ========================================

    @ParameterizedTest
    @ValueSource(strings = {
            "VENDEDOR",
            "GERENTE",
            "CLIENTE"
    })
    @DisplayName("Deve bloquear usuario sem perfil ADMIN")
    void deveBloquearUsuarioSemPermissao(
            String role
    ) throws Exception {

        mockMvc.perform(
                        post(
                                "/pagamentos/sandbox/{id}/aprovar",
                                PAGAMENTO_ID
                        )
                                .header(
                                        "Authorization",
                                        bearer(role)
                                )
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @EnumSource(AcaoPagamento.class)
    @DisplayName("VENDEDOR nao pode executar operacoes sandbox")
    void deveBloquearOperacoesDoVendedor(
            AcaoPagamento acao
    ) throws Exception {

        mockMvc.perform(
                        post(
                                "/pagamentos/sandbox/{id}/{acao}",
                                PAGAMENTO_ID,
                                acao.name().toLowerCase(Locale.ROOT)
                        )
                                .header(
                                        "Authorization",
                                        bearer("VENDEDOR")
                                )
                )
                .andExpect(status().isForbidden());

        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @EnumSource(AcaoPagamento.class)
    @DisplayName("Deve exigir autenticacao no sandbox")
    void deveRejeitarSemToken(
            AcaoPagamento acao
    ) throws Exception {

        mockMvc.perform(
                        post(
                                "/pagamentos/sandbox/{id}/{acao}",
                                PAGAMENTO_ID,
                                acao.name().toLowerCase(Locale.ROOT)
                        )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    // ========================================
    // VALIDACAO
    // ========================================

    @Test
    @DisplayName("Deve rejeitar identificador invalido")
    void deveRejeitarUuidInvalido()
            throws Exception {

        mockMvc.perform(
                        post(
                                "/pagamentos/sandbox/id-invalido/aprovar"
                        )
                                .header(
                                        "Authorization",
                                        bearer("ADMIN")
                                )
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    // ========================================
    // EXCECOES
    // ========================================

    @Test
    @DisplayName("Deve retornar 404 para pagamento indisponivel")
    void deveRetornarNotFound()
            throws Exception {

        when(service.executar(
                PAGAMENTO_ID,
                AcaoPagamento.APROVAR
        )).thenThrow(
                new RecursoNaoEncontradoException(
                        "Pagamento nao encontrado"
                )
        );

        mockMvc.perform(
                        post(
                                "/pagamentos/sandbox/{id}/aprovar",
                                PAGAMENTO_ID
                        )
                                .header(
                                        "Authorization",
                                        bearer("ADMIN")
                                )
                )
                .andExpect(status().isNotFound())

                .andExpect(jsonPath("$.status")
                        .value(404));
    }

    @Test
    @DisplayName("Deve retornar 409 para transicao invalida")
    void deveRetornarConflict()
            throws Exception {

        when(service.executar(
                PAGAMENTO_ID,
                AcaoPagamento.CANCELAR
        )).thenThrow(
                new ConflitoException(
                        "Pagamento nao permite esta operacao"
                )
        );

        mockMvc.perform(
                        post(
                                "/pagamentos/sandbox/{id}/cancelar",
                                PAGAMENTO_ID
                        )
                                .header(
                                        "Authorization",
                                        bearer("ADMIN")
                                )
                )
                .andExpect(status().isConflict())

                .andExpect(jsonPath("$.status")
                        .value(409));
    }

    @Test
    @DisplayName("Deve retornar 502 em falha do provedor")
    void deveRetornarBadGateway()
            throws Exception {

        when(service.executar(
                PAGAMENTO_ID,
                AcaoPagamento.APROVAR
        )).thenThrow(
                new IntegracaoException(
                        "Falha ao confirmar operacao no gateway"
                )
        );

        mockMvc.perform(
                        post(
                                "/pagamentos/sandbox/{id}/aprovar",
                                PAGAMENTO_ID
                        )
                                .header(
                                        "Authorization",
                                        bearer("ADMIN")
                                )
                )
                .andExpect(status().isBadGateway())

                .andExpect(jsonPath("$.status")
                        .value(502));
    }

    // ========================================
    // JWT DE TESTE
    // ========================================

    private String bearer(String role)
            throws Exception {

        var claims = new JWTClaimsSet.Builder()

                .issuer("icompras-test")

                .subject("usuario@example.com")

                .issueTime(Date.from(Instant.now()))

                .expirationTime(Date.from(
                        Instant.now().plusSeconds(3600)
                ))

                .claim("userId", 7L)

                .claim("roles", List.of(role))

                .build();

        var jwt = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                claims
        );

        jwt.sign(new MACSigner(SECRET));

        return "Bearer " + jwt.serialize();
    }

    // ========================================
    // FACTORY METHOD
    // ========================================

    private PagamentoResponse criarResponse(
            StatusPagamento status
    ) {

        Instant data =
                Instant.parse("2026-12-04T12:00:00Z");

        return new PagamentoResponse(
                PAGAMENTO_ID,
                11L,
                new BigDecimal("150.00"),
                "BRL",
                status,
                TipoPagamento.PIX,
                "JUNTOS_SE_FAZ",
                "payments_1234567890",
                "SIMULATED_PIX_NOT_PAYABLE",
                data,
                data,
                status == StatusPagamento.APROVADO
                        ? data
                        : null
        );
    }
}