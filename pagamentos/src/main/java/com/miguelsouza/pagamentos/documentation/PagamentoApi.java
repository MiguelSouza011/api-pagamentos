package com.miguelsouza.pagamentos.documentation;

import com.miguelsouza.pagamentos.dtos.CriarPagamentoRequest;
import com.miguelsouza.pagamentos.dtos.PagamentoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;

import java.util.UUID;

@Tag(
        name = "Pagamentos",
        description = "Criacao e consulta de transacoes financeiras"
)
@SecurityRequirement(name = "bearerAuth")
public interface PagamentoApi {

    @Operation(
            operationId = "criarPagamento",
            summary = "Criar pagamento PIX",
            description = """
                    Inicia uma transacao associada a um pedido.

                    O valor e obtido diretamente do microsservico
                    de pedidos.

                    A chave de idempotencia impede a criacao
                    duplicada da mesma transacao.

                    A reutilizacao da mesma chave com os mesmos
                    dados retorna a transacao existente.

                    A reutilizacao da chave com dados diferentes
                    gera conflito.

                    HTTP 202 nao significa pagamento aprovado.
                    Consulte o campo status da resposta.
                    """,
            requestBody =
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    description = "Dados para criacao do pagamento",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = CriarPagamentoRequest.class
                            ),
                            examples = @ExampleObject(
                                    name = "Pagamento PIX",
                                    value = OpenApiExamples.CRIAR_PAGAMENTO
                            )
                    )
            )
    )
    @ApiResponses({

            @ApiResponse(
                    responseCode = "202",
                    description = """
                            Transacao aceita ou recuperada
                            por idempotencia.
                            """,
                    headers = @Header(
                            name = "Location",
                            description = "URI para consulta da transacao",
                            schema = @Schema(type = "string")
                    ),
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = PagamentoResponse.class
                            ),
                            examples = @ExampleObject(
                                    name = "Pagamento pendente",
                                    value = OpenApiExamples.PAGAMENTO_PENDENTE
                            )
                    )
            ),

            @ApiResponse(
                    responseCode = "400",
                    description = "Dados invalidos ou header obrigatorio ausente",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),

            @ApiResponse(
                    responseCode = "401",
                    description = "Token ausente, invalido ou expirado",
                    content = @Content
            ),

            @ApiResponse(
                    responseCode = "404",
                    description = "Pedido inexistente ou nao pertencente ao cliente",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),

            @ApiResponse(
                    responseCode = "409",
                    description = "Conflito de idempotencia ou pagamento ativo",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class),
                            examples = @ExampleObject(
                                    value = OpenApiExamples.ERRO_CONFLITO
                            )
                    )
            ),

            @ApiResponse(
                    responseCode = "429",
                    description = "Limite de requisicoes excedido no Gateway",
                    content = @Content
            ),

            @ApiResponse(
                    responseCode = "502",
                    description = "Falha na comunicacao com servico dependente",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class),
                            examples = @ExampleObject(
                                    value = OpenApiExamples.ERRO_INTEGRACAO
                            )
                    )
            ),

            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno inesperado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            )
    })
    ResponseEntity<PagamentoResponse> criarPagamento(

            @Parameter(
                    name = "Idempotency-Key",
                    description = "Chave unica de idempotencia",
                    required = true,
                    in = ParameterIn.HEADER,
                    example = "pagamento-pedido-11"
            )
            @RequestHeader("Idempotency-Key")
            @NotBlank
            @Size(max = 100)
            String chaveIdempotencia,

            @Valid
            @RequestBody
            CriarPagamentoRequest request
    );

    @Operation(
            operationId = "consultarPagamento",
            summary = "Consultar pagamento por ID",
            description = """
                    Retorna os dados e o estado atual da transacao.

                    O cliente autenticado somente pode consultar
                    pagamentos de sua propriedade.
                    """
    )
    @ApiResponses({

            @ApiResponse(
                    responseCode = "200",
                    description = "Pagamento encontrado",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = PagamentoResponse.class
                            ),
                            examples = {
                                    @ExampleObject(
                                            name = "Pagamento pendente",
                                            value = OpenApiExamples.PAGAMENTO_PENDENTE
                                    ),
                                    @ExampleObject(
                                            name = "Pagamento aprovado",
                                            value = OpenApiExamples.PAGAMENTO_APROVADO
                                    )
                            }
                    )
            ),

            @ApiResponse(
                    responseCode = "400",
                    description = "Formato UUID invalido",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            ),

            @ApiResponse(
                    responseCode = "401",
                    description = "Autenticacao necessaria",
                    content = @Content
            ),

            @ApiResponse(
                    responseCode = "404",
                    description = "Pagamento nao encontrado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class),
                            examples = @ExampleObject(
                                    value = OpenApiExamples.ERRO_NAO_ENCONTRADO
                            )
                    )
            ),

            @ApiResponse(
                    responseCode = "429",
                    description = "Limite de requisicoes excedido",
                    content = @Content
            ),

            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno inesperado",
                    content = @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = ProblemDetail.class)
                    )
            )
    })
    ResponseEntity<PagamentoResponse> consultarPagamento(

            @Parameter(
                    name = "id",
                    in = ParameterIn.PATH,
                    required = true,
                    description = "Identificador UUID do pagamento",
                    example = "b9a0849c-9825-4520-bb52-2a7049fff390"
            )
            UUID id
    );
}
