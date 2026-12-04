package com.miguelsouza.pedidos.documentation;

import com.miguelsouza.pedidos.dto.NovoPedidoDTO;
import com.miguelsouza.pedidos.dto.PedidoPagamentoDTO;
import com.miguelsouza.pedidos.publisher.representation.DetalhePedidoDTO;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.headers.Header;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;

@Tag(
        name = "Pedidos",
        description = "Criacao e consulta de pedidos"
)
@SecurityRequirement(name = "bearerAuth")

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
        responseCode = "429",
        description = "Limite de requisicoes excedido",
        content = @Content
)
@ApiResponse(
        responseCode = "500",
        description = "Erro interno inesperado",
        content = @Content(
                mediaType = "application/problem+json",
                schema = @Schema(
                        implementation = ErroPedidoSchema.class
                ),
                examples = @ExampleObject(
                        value = OpenApiExamples.ERRO_INTERNO
                )
        )
)
public interface PedidoApi {

    // ========================================
    // CRIAR PEDIDO
    // ========================================

    @Operation(
            operationId = "criarPedido",
            summary = "Criar novo pedido",
            description = """
                    Cria um pedido para o cliente autenticado.

                    O codigo do cliente e obtido do JWT.

                    Os precos dos produtos sao consultados
                    diretamente no microsservico Produtos.

                    O total e calculado pelo servidor.

                    O pedido inicia com status REALIZADO.

                    Esta operacao nao cria um pagamento.
                    Utilize POST /pagamentos para iniciar
                    uma transacao financeira.
                    """,
            requestBody =
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = NovoPedidoDTO.class
                            ),
                            examples = @ExampleObject(
                                    name = "Novo pedido",
                                    value = OpenApiExamples.NOVO_PEDIDO
                            )
                    )
            )
    )
    @ApiResponse(
            responseCode = "201",
            description = "Pedido criado com sucesso",
            headers = @Header(
                    name = "Location",
                    description = "URI para consulta do pedido",
                    schema = @Schema(type = "string")
            ),
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = PedidoPagamentoDTO.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.PEDIDO_REALIZADO
                    )
            )
    )
    @ApiResponse(
            responseCode = "400",
            description = "Dados invalidos ou regra de negocio violada",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ErroPedidoSchema.class
                    ),
                    examples = {
                            @ExampleObject(
                                    name = "Validacao dos campos",
                                    value = OpenApiExamples.ERRO_VALIDACAO
                            ),
                            @ExampleObject(
                                    name = "Regra de negocio",
                                    value = OpenApiExamples.ERRO_REGRA_NEGOCIO
                            )
                    }
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "Recurso dependente nao encontrado",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ErroPedidoSchema.class
                    )
            )
    )
    @ApiResponse(
            responseCode = "502",
            description = "Falha na comunicacao entre microsservicos",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ErroPedidoSchema.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.ERRO_INTEGRACAO
                    )
            )
    )
    @ApiResponse(
            responseCode = "503",
            description = "Servico dependente indisponivel",
            headers = @Header(
                    name = "Retry-After",
                    description = "Tempo de espera quando o circuito esta aberto",
                    schema = @Schema(
                            type = "integer",
                            example = "10"
                    )
            ),
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ErroPedidoSchema.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.SERVICO_INDISPONIVEL
                    )
            )
    )
    ResponseEntity<PedidoPagamentoDTO> create(
            NovoPedidoDTO dto
    );

    // ========================================
    // CONSULTAR PEDIDO DETALHADO
    // ========================================

    @Operation(
            operationId = "consultarPedido",
            summary = "Consultar detalhes do pedido",
            description = """
                    Retorna os dados detalhados do pedido,
                    incluindo cliente, itens, valor total e status.

                    Somente o cliente proprietario pode
                    consultar o pedido.

                    A confirmacao do pagamento e processada
                    de forma assincrona atraves do Kafka.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Pedido encontrado com sucesso",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = DetalhePedidoDTO.class
                    ),
                    examples = @ExampleObject(
                            name = "Pedido detalhado",
                            summary = "Pedido com pagamento confirmado",
                            value = OpenApiExamples.PEDIDO_DETALHADO
                    )
            )
    )
    @ApiResponse(
            responseCode = "400",
            description = "Formato do codigo invalido",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ErroPedidoSchema.class
                    )
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "Pedido ou recurso dependente nao encontrado",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ErroPedidoSchema.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.ERRO_NAO_ENCONTRADO
                    )
            )
    )
    @ApiResponse(
            responseCode = "502",
            description = "Falha de integracao",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ErroPedidoSchema.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.ERRO_INTEGRACAO
                    )
            )
    )
    @ApiResponse(
            responseCode = "503",
            description = "Servico dependente indisponivel",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ErroPedidoSchema.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.SERVICO_INDISPONIVEL
                    )
            )
    )
    ResponseEntity<DetalhePedidoDTO> obterDetalhesPedido(

            @Parameter(
                    name = "codigo",
                    in = ParameterIn.PATH,
                    required = true,
                    description = "Identificador do pedido",
                    example = "11"
            )
            Long codigo
    );

    // ========================================
    // CONSULTAR PEDIDO PARA PAGAMENTO
    // ========================================

    @Operation(
            operationId = "consultarPedidoParaPagamento",
            summary = "Consultar dados financeiros do pedido",
            description = """
                    Retorna os dados financeiros persistidos
                    do pedido.

                    Utilizado pelo microsservico Pagamentos
                    para obter o valor oficial da transacao.

                    Nao recalcula o valor com base no preco
                    atual dos produtos.

                    Nao cria nem confirma pagamentos.

                    Exige que o usuario autenticado seja
                    proprietario do pedido.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Dados financeiros encontrados",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = PedidoPagamentoDTO.class
                    ),
                    examples = {
                            @ExampleObject(
                                    name = "Aguardando pagamento",
                                    value = OpenApiExamples.PEDIDO_REALIZADO
                            ),
                            @ExampleObject(
                                    name = "Pagamento confirmado",
                                    value = OpenApiExamples.PEDIDO_PAGO
                            )
                    }
            )
    )
    @ApiResponse(
            responseCode = "400",
            description = "Formato do codigo invalido",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ErroPedidoSchema.class
                    )
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "Pedido inexistente ou nao pertencente ao usuario",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ErroPedidoSchema.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.ERRO_NAO_ENCONTRADO
                    )
            )
    )
    ResponseEntity<PedidoPagamentoDTO> consultarParaPagamento(

            @Parameter(
                    name = "codigo",
                    in = ParameterIn.PATH,
                    required = true,
                    description = "Identificador unico do pedido",
                    example = "11"
            )
            Long codigo
    );
}