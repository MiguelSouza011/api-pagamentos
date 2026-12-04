package com.miguelsouza.pagamentos.controller;

import com.miguelsouza.pagamentos.dtos.CriarPagamentoRequest;
import com.miguelsouza.pagamentos.dtos.PagamentoResponse;
import com.miguelsouza.pagamentos.exception.ConflitoException;
import com.miguelsouza.pagamentos.exception.IntegracaoException;
import com.miguelsouza.pagamentos.exception.RecursoNaoEncontradoException;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import com.miguelsouza.pagamentos.model.enums.TipoPagamento;
import com.miguelsouza.pagamentos.security.ClienteAutenticadoService;
import com.miguelsouza.pagamentos.security.SecurityConfig;
import com.miguelsouza.pagamentos.service.PagamentoService;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.endsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
        controllers = PagamentoController.class,
        properties = {
                "security.jwt.secret=chave-exclusiva-testes-jwt-hs256-2026",
                "security.jwt.issuer=icompras-test"
        }
)
@Import({
        SecurityConfig.class,
        ClienteAutenticadoService.class
})
@DisplayName("API HTTP de pagamentos")
class PagamentoControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PagamentoService service;

    private static final String SECRET =
            "chave-exclusiva-testes-jwt-hs256-2026";

    private static final String ISSUER =
            "icompras-test";

    private static final Long CODIGO_CLIENTE = 7L;

    private static final Long CODIGO_PEDIDO = 11L;

    private static final UUID PAGAMENTO_ID =
            UUID.fromString(
                    "550e8400-e29b-41d4-a716-446655440000"
            );

    private static final String CHAVE_IDEMPOTENCIA =
            "pagamento-pedido-11";

    private static final String REQUEST_VALIDO = """
            {
                "codigoPedido": 11,
                "tipoPagamento": "PIX"
            }
            """;

    // ========================================
    // CRIACAO DE PAGAMENTO
    // ========================================

    @Test
    @DisplayName("POST deve retornar 202 e Location")
    void deveCriarPagamento() throws Exception {

        var response = criarResponse();

        when(service.criarPagamento(
                eq(new CriarPagamentoRequest(
                        CODIGO_PEDIDO,
                        TipoPagamento.PIX
                )),
                eq(CODIGO_CLIENTE),
                eq(CHAVE_IDEMPOTENCIA)
        )).thenReturn(response);

        mockMvc.perform(
                        post("/pagamentos")
                                .header(
                                        "Authorization",
                                        bearerValido()
                                )
                                .header(
                                        "Idempotency-Key",
                                        CHAVE_IDEMPOTENCIA
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(REQUEST_VALIDO)
                )
                .andExpect(status().isAccepted())

                .andExpect(header().string(
                        "Location",
                        endsWith(
                                "/pagamentos/" + PAGAMENTO_ID
                        )
                ))

                .andExpect(jsonPath("$.id")
                        .value(PAGAMENTO_ID.toString()))

                .andExpect(jsonPath("$.codigoPedido")
                        .value(11))

                .andExpect(jsonPath("$.valor")
                        .value(150.00))

                .andExpect(jsonPath("$.status")
                        .value("PENDENTE"))

                .andExpect(jsonPath("$.tipoPagamento")
                        .value("PIX"));

        verify(service).criarPagamento(
                eq(new CriarPagamentoRequest(
                        CODIGO_PEDIDO,
                        TipoPagamento.PIX
                )),
                eq(CODIGO_CLIENTE),
                eq(CHAVE_IDEMPOTENCIA)
        );
    }

    // ========================================
    // CONSULTA
    // ========================================

    @Test
    @DisplayName("GET deve consultar pagamento autenticado")
    void deveConsultarPagamento() throws Exception {

        when(service.consultarPagamento(
                PAGAMENTO_ID,
                CODIGO_CLIENTE
        )).thenReturn(criarResponse());

        mockMvc.perform(
                        get("/pagamentos/{id}", PAGAMENTO_ID)
                                .header(
                                        "Authorization",
                                        bearerValido()
                                )
                )
                .andExpect(status().isOk())

                .andExpect(jsonPath("$.id")
                        .value(PAGAMENTO_ID.toString()))

                .andExpect(jsonPath("$.status")
                        .value("PENDENTE"))

                .andExpect(jsonPath("$.moeda")
                        .value("BRL"));

        verify(service).consultarPagamento(
                PAGAMENTO_ID,
                CODIGO_CLIENTE
        );
    }

    // ========================================
    // AUTENTICACAO
    // ========================================

    @Test
    @DisplayName("POST sem token deve retornar 401")
    void deveRejeitarCriacaoSemToken()
            throws Exception {

        mockMvc.perform(
                        post("/pagamentos")
                                .header(
                                        "Idempotency-Key",
                                        CHAVE_IDEMPOTENCIA
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(REQUEST_VALIDO)
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("GET sem token deve retornar 401")
    void deveRejeitarConsultaSemToken()
            throws Exception {

        mockMvc.perform(
                        get("/pagamentos/{id}", PAGAMENTO_ID)
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("Deve rejeitar token malformado")
    void deveRejeitarTokenInvalido()
            throws Exception {

        mockMvc.perform(
                        get("/pagamentos/{id}", PAGAMENTO_ID)
                                .header(
                                        "Authorization",
                                        "Bearer token-invalido"
                                )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("Deve rejeitar assinatura JWT incorreta")
    void deveRejeitarAssinaturaInvalida()
            throws Exception {

        String token = gerarToken(
                "outra-chave-exclusiva-testes-hs256-2026",
                ISSUER,
                Instant.now().plusSeconds(3600),
                CODIGO_CLIENTE
        );

        mockMvc.perform(
                        get("/pagamentos/{id}", PAGAMENTO_ID)
                                .header(
                                        "Authorization",
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("Deve rejeitar token expirado")
    void deveRejeitarTokenExpirado()
            throws Exception {

        String token = gerarToken(
                SECRET,
                ISSUER,
                Instant.now().minusSeconds(300),
                CODIGO_CLIENTE
        );

        mockMvc.perform(
                        get("/pagamentos/{id}", PAGAMENTO_ID)
                                .header(
                                        "Authorization",
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("Deve rejeitar emissor JWT incorreto")
    void deveRejeitarIssuerInvalido()
            throws Exception {

        String token = gerarToken(
                SECRET,
                "issuer-invalido",
                Instant.now().plusSeconds(3600),
                CODIGO_CLIENTE
        );

        mockMvc.perform(
                        get("/pagamentos/{id}", PAGAMENTO_ID)
                                .header(
                                        "Authorization",
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("Deve rejeitar JWT sem identificador de cliente")
    void deveRejeitarTokenSemUserId()
            throws Exception {

        String token = gerarToken(
                SECRET,
                ISSUER,
                Instant.now().plusSeconds(3600),
                null
        );

        mockMvc.perform(
                        get("/pagamentos/{id}", PAGAMENTO_ID)
                                .header(
                                        "Authorization",
                                        "Bearer " + token
                                )
                )
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(service);
    }

    // ========================================
    // VALIDACAO HTTP
    // ========================================

    @Test
    @DisplayName("Deve exigir Idempotency-Key")
    void deveRejeitarChaveAusente()
            throws Exception {

        mockMvc.perform(
                        post("/pagamentos")
                                .header(
                                        "Authorization",
                                        bearerValido()
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(REQUEST_VALIDO)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "",
            " ",
            "   "
    })
    @DisplayName("Deve rejeitar chave de idempotencia vazia")
    void deveRejeitarChaveVazia(String chave)
            throws Exception {

        mockMvc.perform(
                        post("/pagamentos")
                                .header(
                                        "Authorization",
                                        bearerValido()
                                )
                                .header(
                                        "Idempotency-Key",
                                        chave
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(REQUEST_VALIDO)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("Deve rejeitar chave superior a 100 caracteres")
    void deveRejeitarChaveMuitoLonga()
            throws Exception {

        mockMvc.perform(
                        post("/pagamentos")
                                .header(
                                        "Authorization",
                                        bearerValido()
                                )
                                .header(
                                        "Idempotency-Key",
                                        "a".repeat(101)
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(REQUEST_VALIDO)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"codigoPedido\":0,\"tipoPagamento\":\"PIX\"}",
            "{\"codigoPedido\":-1,\"tipoPagamento\":\"PIX\"}",
            "{\"codigoPedido\":11}",
            "{\"tipoPagamento\":\"PIX\"}",
            "{\"codigoPedido\":11,\"tipoPagamento\":\"INVALIDO\"}"
    })
    @DisplayName("Deve rejeitar corpo invalido")
    void deveRejeitarRequestInvalido(String body)
            throws Exception {

        mockMvc.perform(
                        post("/pagamentos")
                                .header(
                                        "Authorization",
                                        bearerValido()
                                )
                                .header(
                                        "Idempotency-Key",
                                        CHAVE_IDEMPOTENCIA
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(body)
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    @Test
    @DisplayName("Deve rejeitar UUID invalido")
    void deveRejeitarUuidInvalido()
            throws Exception {

        mockMvc.perform(
                        get("/pagamentos/uuid-invalido")
                                .header(
                                        "Authorization",
                                        bearerValido()
                                )
                )
                .andExpect(status().isBadRequest());

        verifyNoInteractions(service);
    }

    // ========================================
    // TRATAMENTO DE EXCECOES
    // ========================================

    @Test
    @DisplayName("Deve retornar 404 para pagamento nao encontrado")
    void deveRetornarNotFound()
            throws Exception {

        when(service.consultarPagamento(
                PAGAMENTO_ID,
                CODIGO_CLIENTE
        )).thenThrow(
                new RecursoNaoEncontradoException(
                        "Pagamento não encontrado"
                )
        );

        mockMvc.perform(
                        get("/pagamentos/{id}", PAGAMENTO_ID)
                                .header(
                                        "Authorization",
                                        bearerValido()
                                )
                )
                .andExpect(status().isNotFound())

                .andExpect(jsonPath("$.status")
                        .value(404))

                .andExpect(jsonPath("$.detail")
                        .value("Pagamento não encontrado"));
    }

    @Test
    @DisplayName("Deve retornar 409 para conflito de idempotencia")
    void deveRetornarConflict()
            throws Exception {

        when(service.criarPagamento(
                any(CriarPagamentoRequest.class),
                eq(CODIGO_CLIENTE),
                eq(CHAVE_IDEMPOTENCIA)
        )).thenThrow(
                new ConflitoException(
                        "Chave de idempotência já utilizada"
                )
        );

        mockMvc.perform(
                        post("/pagamentos")
                                .header(
                                        "Authorization",
                                        bearerValido()
                                )
                                .header(
                                        "Idempotency-Key",
                                        CHAVE_IDEMPOTENCIA
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(REQUEST_VALIDO)
                )
                .andExpect(status().isConflict())

                .andExpect(jsonPath("$.status")
                        .value(409));
    }

    @Test
    @DisplayName("Deve retornar 502 quando consulta ao pedido falha")
    void deveRetornarBadGateway()
            throws Exception {

        when(service.criarPagamento(
                any(CriarPagamentoRequest.class),
                eq(CODIGO_CLIENTE),
                eq(CHAVE_IDEMPOTENCIA)
        )).thenThrow(
                new IntegracaoException(
                        "Não foi possível consultar o pedido"
                )
        );

        mockMvc.perform(
                        post("/pagamentos")
                                .header(
                                        "Authorization",
                                        bearerValido()
                                )
                                .header(
                                        "Idempotency-Key",
                                        CHAVE_IDEMPOTENCIA
                                )
                                .contentType(
                                        MediaType.APPLICATION_JSON
                                )
                                .content(REQUEST_VALIDO)
                )
                .andExpect(status().isBadGateway())

                .andExpect(jsonPath("$.status")
                        .value(502));
    }

    @Test
    @DisplayName("Nao deve expor detalhes internos em erro 500")
    void deveOcultarErroInterno()
            throws Exception {

        when(service.consultarPagamento(
                PAGAMENTO_ID,
                CODIGO_CLIENTE
        )).thenThrow(
                new RuntimeException(
                        "Detalhe interno do banco de dados"
                )
        );

        mockMvc.perform(
                        get("/pagamentos/{id}", PAGAMENTO_ID)
                                .header(
                                        "Authorization",
                                        bearerValido()
                                )
                )
                .andExpect(status().isInternalServerError())

                .andExpect(jsonPath("$.status")
                        .value(500))

                .andExpect(jsonPath("$.detail")
                        .value(
                                "Não foi possível concluir a operação"
                        ));
    }

    // ========================================
    // TOKEN JWT DE TESTE
    // ========================================

    private String bearerValido() throws Exception {

        return "Bearer " + gerarToken(
                SECRET,
                ISSUER,
                Instant.now().plusSeconds(3600),
                CODIGO_CLIENTE
        );
    }

    private String gerarToken(
            String secret,
            String issuer,
            Instant expiracao,
            Long codigoCliente
    ) throws Exception {

        var claims = new JWTClaimsSet.Builder()

                .issuer(issuer)

                .subject("cliente@example.com")

                .issueTime(Date.from(
                        Instant.now().minusSeconds(600)
                ))

                .expirationTime(Date.from(expiracao))

                .claim(
                        "roles",
                        List.of("VENDEDOR")
                );

        if (codigoCliente != null) {

            claims.claim(
                    "userId",
                    codigoCliente
            );
        }

        var jwt = new SignedJWT(
                new JWSHeader(JWSAlgorithm.HS256),
                claims.build()
        );

        jwt.sign(new MACSigner(secret));

        return jwt.serialize();
    }

    // ========================================
    // FACTORY METHOD
    // ========================================

    private PagamentoResponse criarResponse() {

        Instant data =
                Instant.parse("2026-12-04T12:00:00Z");

        return new PagamentoResponse(
                PAGAMENTO_ID,
                CODIGO_PEDIDO,
                new BigDecimal("150.00"),
                "BRL",
                StatusPagamento.PENDENTE,
                TipoPagamento.PIX,
                "JUNTOS_SE_FAZ",
                "payments_1234567890",
                "SIMULATED_PIX_NOT_PAYABLE",
                data,
                data,
                null
        );
    }
}
