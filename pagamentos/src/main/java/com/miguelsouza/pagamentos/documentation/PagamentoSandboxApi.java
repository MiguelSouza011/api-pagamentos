package com.miguelsouza.pagamentos.documentation;

import com.miguelsouza.pagamentos.dtos.PagamentoResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;

import java.util.UUID;

@Tag(
        name = "Pagamentos - Sandbox",
        description = """
                Operacoes exclusivas do ambiente de testes.

                Permite simular a aprovacao, recusa e
                cancelamento de transacoes PIX.

                Requer perfil ADMIN e propriedade do pagamento.
                """
)
@SecurityRequirement(name = "bearerAuth")

@ApiResponse(
        responseCode = "400",
        description = "Identificador invalido"
)
@ApiResponse(
        responseCode = "401",
        description = "Token ausente, invalido ou expirado",
        content = @Content
)
@ApiResponse(
        responseCode = "403",
        description = "Usuario sem permissao",
        content = @Content
)
@ApiResponse(
        responseCode = "404",
        description = "Pagamento nao encontrado ou sandbox indisponivel"
)
@ApiResponse(
        responseCode = "409",
        description = "Transicao de status nao permitida"
)
@ApiResponse(
        responseCode = "429",
        description = "Limite de requisicoes excedido",
        content = @Content
)
@ApiResponse(
        responseCode = "502",
        description = "Falha de comunicacao com o provedor"
)
@ApiResponse(
        responseCode = "500",
        description = "Erro interno inesperado"
)
public interface PagamentoSandboxApi {

    // ========================================
    // APROVAR PAGAMENTO
    // ========================================

    @Operation(
            operationId = "aprovarPagamentoSandbox",
            summary = "Simular aprovacao de pagamento",
            description = """
                    Solicita a aprovacao de uma transacao
                    pendente no ambiente sandbox.

                    A confirmacao e persistida localmente.

                    Um evento de pagamento aprovado e registrado
                    no Transactional Outbox para publicacao no Kafka.

                    O microsservico Pedidos processa o evento
                    de forma assincrona.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Pagamento aprovado",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = PagamentoResponse.class
                    ),
                    examples = @ExampleObject(
                            name = "Pagamento aprovado",
                            value = OpenApiExamples.PAGAMENTO_APROVADO
                    )
            )
    )
    ResponseEntity<PagamentoResponse> aprovar(

            @Parameter(
                    name = "id",
                    in = ParameterIn.PATH,
                    required = true,
                    description = "Identificador interno do pagamento",
                    example = "550e8400-e29b-41d4-a716-446655440000"
            )
            UUID id
    );

    // ========================================
    // RECUSAR PAGAMENTO
    // ========================================

    @Operation(
            operationId = "recusarPagamentoSandbox",
            summary = "Simular recusa de pagamento",
            description = """
                    Solicita a recusa de uma transacao pendente
                    no ambiente sandbox do provedor.

                    Atualiza o estado local para RECUSADO.

                    Nao publica evento de pagamento aprovado.

                    Nao confirma financeiramente o pedido.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Pagamento recusado com sucesso",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = PagamentoResponse.class
                    ),
                    examples = @ExampleObject(
                            name = "Pagamento recusado",
                            summary = "Transacao recusada pelo provedor",
                            value = OpenApiExamples.PAGAMENTO_RECUSADO
                    )
            )
    )
    ResponseEntity<PagamentoResponse> recusar(

            @Parameter(
                    name = "id",
                    in = ParameterIn.PATH,
                    required = true,
                    description = "Identificador interno do pagamento",
                    example = "550e8400-e29b-41d4-a716-446655440001"
            )
            UUID id
    );

    // ========================================
    // CANCELAR PAGAMENTO
    // ========================================

    @Operation(
            operationId = "cancelarPagamentoSandbox",
            summary = "Simular cancelamento de pagamento",
            description = """
                    Solicita o cancelamento de uma transacao
                    pendente no ambiente sandbox.

                    Atualiza o estado local para CANCELADO.

                    Nao representa estorno ou devolucao
                    de um pagamento aprovado.

                    Nao publica evento de pagamento aprovado.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Pagamento cancelado com sucesso",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = PagamentoResponse.class
                    ),
                    examples = @ExampleObject(
                            name = "Pagamento cancelado",
                            summary = "Transacao cancelada no sandbox",
                            value = OpenApiExamples.PAGAMENTO_CANCELADO
                    )
            )
    )
    ResponseEntity<PagamentoResponse> cancelar(

            @Parameter(
                    name = "id",
                    in = ParameterIn.PATH,
                    required = true,
                    description = "Identificador interno do pagamento",
                    example = "550e8400-e29b-41d4-a716-446655440002"
            )
            UUID id
    );
}