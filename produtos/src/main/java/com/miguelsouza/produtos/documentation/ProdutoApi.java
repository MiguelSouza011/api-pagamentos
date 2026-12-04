package com.miguelsouza.produtos.documentation;

import com.miguelsouza.produtos.dto.ProdutoDTO;
import com.miguelsouza.produtos.dto.ProdutoResponseDTO;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;

import java.util.List;

@Tag(
        name = "Produtos",
        description = "Gerenciamento do catalogo de produtos"
)
@SecurityRequirement(name = "bearerAuth")

@ApiResponse(
        responseCode = "401",
        description = "Token ausente, invalido ou expirado",
        content = @Content
)
@ApiResponse(
        responseCode = "403",
        description = "Usuario sem permissao para executar a operacao",
        content = @Content
)
@ApiResponse(
        responseCode = "429",
        description = "Limite de requisicoes excedido no Gateway",
        content = @Content
)
@ApiResponse(
        responseCode = "500",
        description = "Erro interno inesperado"
)
public interface ProdutoApi {

    // ========================================
    // CADASTRAR PRODUTO
    // ========================================

    @Operation(
            operationId = "cadastrarProduto",
            summary = "Cadastrar produto",
            description = """
                    Cadastra um novo produto no catalogo.

                    O valor unitario deve ser positivo e possuir
                    no maximo duas casas decimais.

                    O produto e criado inicialmente como ativo.

                    Permissao necessaria: ADMIN.
                    """,
            requestBody =
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    description = "Dados do novo produto",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ProdutoDTO.class
                            ),
                            examples = @ExampleObject(
                                    name = "Novo produto",
                                    value = OpenApiExamples.PRODUTO_REQUEST
                            )
                    )
            )
    )
    @ApiResponse(
            responseCode = "200",
            description = "Produto cadastrado com sucesso",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = ProdutoResponseDTO.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.PRODUTO_RESPONSE
                    )
            )
    )
    @ApiResponse(
            responseCode = "400",
            description = "Dados do produto invalidos",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ErroValidacaoSchema.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.ERRO_VALIDACAO
                    )
            )
    )
    ResponseEntity<ProdutoResponseDTO> salvar(ProdutoDTO dto);

    // ========================================
    // CONSULTAR PRODUTO
    // ========================================

    @Operation(
            operationId = "consultarProduto",
            summary = "Consultar produto por codigo",
            description = """
                    Retorna os dados de um produto ativo.

                    Este endpoint tambem e utilizado pelo
                    microsservico de pedidos para consultar
                    o valor unitario oficial do produto.

                    Perfis permitidos:
                    VENDEDOR, GERENTE e ADMIN.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Produto encontrado",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = ProdutoResponseDTO.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.PRODUTO_RESPONSE
                    )
            )
    )
    @ApiResponse(
            responseCode = "400",
            description = "Dados do produto invalidos",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ErroValidacaoSchema.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.ERRO_VALIDACAO
                    )
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "Produto inexistente ou inativo",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ProblemDetail.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.PRODUTO_NAO_ENCONTRADO
                    )
            )
    )
    ResponseEntity<ProdutoResponseDTO> obterPorCodigo(

            @Parameter(
                    name = "codigo",
                    in = ParameterIn.PATH,
                    description = "Identificador unico do produto",
                    required = true,
                    example = "1"
            )
            Long codigo
    );

    // ========================================
    // LISTAR PRODUTOS
    // ========================================

    @Operation(
            operationId = "listarProdutos",
            summary = "Listar produtos ativos",
            description = """
                    Retorna todos os produtos ativos do catalogo.

                    Produtos desativados nao sao retornados.

                    A operacao atualmente nao possui paginacao.

                    Perfis permitidos:
                    VENDEDOR, GERENTE e ADMIN.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Lista de produtos ativos",
            content = @Content(
                    mediaType = "application/json",
                    array = @ArraySchema(
                            schema = @Schema(
                                    implementation = ProdutoResponseDTO.class
                            )
                    ),
                    examples = {
                            @ExampleObject(
                                    name = "Catalogo preenchido",
                                    value = OpenApiExamples.PRODUTOS_RESPONSE
                            ),
                            @ExampleObject(
                                    name = "Catalogo vazio",
                                    value = OpenApiExamples.PRODUTOS_VAZIOS
                            )
                    }
            )
    )
    ResponseEntity<List<ProdutoResponseDTO>> listarTodos();

    // ========================================
    // ATUALIZAR PRODUTO
    // ========================================

    @Operation(
            operationId = "atualizarProduto",
            summary = "Atualizar produto",
            description = """
                    Atualiza o nome e o valor unitario
                    de um produto ativo.

                    O novo preco sera utilizado em novos pedidos.

                    Permissao necessaria: ADMIN.
                    """,
            requestBody =
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    description = "Novos dados do produto",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ProdutoDTO.class
                            ),
                            examples = @ExampleObject(
                                    name = "Atualizacao de produto",
                                    value = OpenApiExamples.ATUALIZAR_PRODUTO_REQUEST
                            )
                    )
            )
    )
    @ApiResponse(
            responseCode = "200",
            description = "Produto atualizado com sucesso",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = ProdutoResponseDTO.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.PRODUTO_ATUALIZADO
                    )
            )
    )
    @ApiResponse(
            responseCode = "400",
            description = "Dados do produto invalidos",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ErroValidacaoSchema.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.ERRO_VALIDACAO
                    )
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "Produto inexistente ou inativo",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ProblemDetail.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.PRODUTO_NAO_ENCONTRADO
                    )
            )
    )
    ResponseEntity<ProdutoResponseDTO> atualizar(

            @Parameter(
                    name = "codigo",
                    in = ParameterIn.PATH,
                    required = true,
                    description = "Identificador do produto",
                    example = "1"
            )
            Long codigo,

            ProdutoDTO dto
    );

    // ========================================
    // DESATIVAR PRODUTO
    // ========================================

    @Operation(
            operationId = "desativarProduto",
            summary = "Desativar produto",
            description = """
                    Realiza a exclusao logica do produto.

                    O registro permanece no banco de dados,
                    mas o atributo ativo passa a ser false.

                    Produtos desativados nao ficam disponiveis
                    para novos pedidos.

                    Permissao necessaria: ADMIN.
                    """
    )
    @ApiResponse(
            responseCode = "204",
            description = "Produto desativado com sucesso",
            content = @Content
    )
    @ApiResponse(
            responseCode = "400",
            description = "Dados do produto invalidos",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ErroValidacaoSchema.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.ERRO_VALIDACAO
                    )
            )
    )
    @ApiResponse(
            responseCode = "404",
            description = "Produto inexistente ou inativo",
            content = @Content(
                    mediaType = "application/problem+json",
                    schema = @Schema(
                            implementation = ProblemDetail.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.PRODUTO_NAO_ENCONTRADO
                    )
            )
    )
    ResponseEntity<Void> deletar(

            @Parameter(
                    name = "codigo",
                    in = ParameterIn.PATH,
                    required = true,
                    description = "Identificador do produto",
                    example = "1"
            )
            Long codigo
    );
}