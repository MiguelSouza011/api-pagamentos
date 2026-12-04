package com.miguelsouza.clientes.documentation;

import com.miguelsouza.clientes.dto.ClienteRequestDTO;
import com.miguelsouza.clientes.dto.ClienteResponseDTO;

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

import org.springframework.http.ResponseEntity;

import java.util.List;

@Tag(
        name = "Clientes",
        description = "Gerenciamento de dados cadastrais"
)
@SecurityRequirement(name = "bearerAuth")

@ApiResponse(
        responseCode = "401",
        description = "Autenticacao necessaria"
)
@ApiResponse(
        responseCode = "403",
        description = "Usuario sem permissao"
)
@ApiResponse(
        responseCode = "429",
        description = "Limite de requisicoes excedido",
        content = @Content
)
@ApiResponse(
        responseCode = "500",
        description = "Erro interno inesperado"
)
public interface ClienteApi {

    // ========================================
    // CADASTRAR CLIENTE
    // ========================================

    @Operation(
            operationId = "cadastrarCliente",
            summary = "Cadastrar cliente",
            description = """
                    Cadastra um cliente no sistema.

                    Perfis permitidos:
                    VENDEDOR, GERENTE e ADMIN.

                    O CPF deve ser valido e unico.
                    """,
            requestBody =
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ClienteRequestDTO.class
                            ),
                            examples = @ExampleObject(
                                    value = OpenApiExamples.CLIENTE_REQUEST
                            )
                    )
            )
    )
    @ApiResponse(
            responseCode = "200",
            description = "Cliente cadastrado",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = ClienteResponseDTO.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.CLIENTE_RESPONSE
                    )
            )
    )
    @ApiResponse(
            responseCode = "400",
            description = "Dados cadastrais invalidos"
    )
    ResponseEntity<ClienteResponseDTO> salvar(
            ClienteRequestDTO dto
    );

    // ========================================
    // CONSULTAR CLIENTE
    // ========================================

    @Operation(
            operationId = "consultarCliente",
            summary = "Consultar cliente por codigo",
            description = "Retorna os dados de um cliente ativo."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Cliente encontrado",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = ClienteResponseDTO.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.CLIENTE_RESPONSE
                    )
            )
    )
    @ApiResponse(
            responseCode = "400",
            description = "Formato do codigo invalido"
    )
    @ApiResponse(
            responseCode = "404",
            description = "Cliente inexistente ou inativo"
    )
    ResponseEntity<ClienteResponseDTO> obterPorCodigo(

            @Parameter(
                    name = "codigo",
                    in = ParameterIn.PATH,
                    required = true,
                    description = "Identificador do cliente",
                    example = "1"
            )
            Long codigo
    );

    // ========================================
    // LISTAR CLIENTES
    // ========================================

    @Operation(
            operationId = "listarClientes",
            summary = "Listar clientes ativos",
            description = """
                    Retorna todos os clientes ativos.

                    Clientes inativos nao sao retornados.

                    A operacao atualmente nao possui paginacao.
                    """
    )
    @ApiResponse(
            responseCode = "200",
            description = "Lista de clientes",
            content = @Content(
                    mediaType = "application/json",
                    array = @ArraySchema(
                            schema = @Schema(
                                    implementation = ClienteResponseDTO.class
                            )
                    ),
                    examples = {
                            @ExampleObject(
                                    name = "Lista preenchida",
                                    value = OpenApiExamples.CLIENTES_RESPONSE
                            ),
                            @ExampleObject(
                                    name = "Lista vazia",
                                    value = "[]"
                            )
                    }
            )
    )
    ResponseEntity<List<ClienteResponseDTO>> listarTodos();

    // ========================================
    // ATUALIZAR CLIENTE
    // ========================================

    @Operation(
            operationId = "atualizarCliente",
            summary = "Atualizar dados cadastrais",
            description = """
                    Atualiza os dados de um cliente ativo.

                    Perfis permitidos: GERENTE e ADMIN.

                    O CPF nao pode pertencer a outro cliente.
                    """,
            requestBody =
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = ClienteRequestDTO.class
                            ),
                            examples = @ExampleObject(
                                    value = OpenApiExamples.CLIENTE_REQUEST
                            )
                    )
            )
    )
    @ApiResponse(
            responseCode = "200",
            description = "Cliente atualizado",
            content = @Content(
                    mediaType = "application/json",
                    schema = @Schema(
                            implementation = ClienteResponseDTO.class
                    ),
                    examples = @ExampleObject(
                            value = OpenApiExamples.CLIENTE_RESPONSE
                    )
            )
    )
    @ApiResponse(
            responseCode = "400",
            description = "Dados cadastrais invalidos"
    )
    @ApiResponse(
            responseCode = "404",
            description = "Cliente inexistente ou inativo"
    )
    ResponseEntity<ClienteResponseDTO> atualizar(

            @Parameter(
                    name = "codigo",
                    in = ParameterIn.PATH,
                    required = true,
                    description = "Identificador do cliente",
                    example = "1"
            )
            Long codigo,

            ClienteRequestDTO dto
    );

    // ========================================
    // EXCLUIR CLIENTE
    // ========================================

    @Operation(
            operationId = "excluirCliente",
            summary = "Desativar cliente",
            description = """
                    Realiza a exclusao logica do cliente.

                    O registro permanece no banco de dados,
                    mas seu atributo ativo passa a ser false.

                    Somente ADMIN pode executar esta operacao.
                    """
    )
    @ApiResponse(
            responseCode = "204",
            description = "Cliente desativado com sucesso",
            content = @Content
    )
    @ApiResponse(
            responseCode = "400",
            description = "Formato do codigo invalido"
    )
    @ApiResponse(
            responseCode = "404",
            description = "Cliente inexistente ou inativo"
    )
    ResponseEntity<Void> deletar(

            @Parameter(
                    name = "codigo",
                    in = ParameterIn.PATH,
                    required = true,
                    description = "Identificador do cliente",
                    example = "1"
            )
            Long codigo
    );
}
