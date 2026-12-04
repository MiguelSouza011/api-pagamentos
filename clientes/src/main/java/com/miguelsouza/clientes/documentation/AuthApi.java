package com.miguelsouza.clientes.documentation;

import com.miguelsouza.clientes.dto.AuthDtos.LoginRequest;
import com.miguelsouza.clientes.dto.AuthDtos.RegisterRequest;
import com.miguelsouza.clientes.dto.AuthDtos.TokenResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.http.ResponseEntity;

@Tag(
        name = "Autenticacao",
        description = "Registro de usuarios e emissao de tokens JWT"
)
public interface AuthApi {

    @Operation(
            operationId = "login",
            summary = "Autenticar usuario",
            description = """
                    Valida as credenciais e retorna um token JWT.

                    Utilize o token retornado no botao Authorize
                    do Swagger UI.

                    O token deve ser enviado no cabecalho
                    Authorization utilizando o esquema Bearer.

                    Usuarios inativos nao podem autenticar-se.
                    """,
            requestBody =
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = LoginRequest.class
                            ),
                            examples = @ExampleObject(
                                    name = "Credenciais",
                                    value = OpenApiExamples.LOGIN_REQUEST
                            )
                    )
            )
    )
    @ApiResponses({

            @ApiResponse(
                    responseCode = "200",
                    description = "Autenticacao realizada com sucesso",
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = TokenResponse.class
                            ),
                            examples = @ExampleObject(
                                    value = OpenApiExamples.TOKEN_RESPONSE
                            )
                    )
            ),

            @ApiResponse(
                    responseCode = "400",
                    description = "Credenciais com formato invalido"
            ),

            @ApiResponse(
                    responseCode = "401",
                    description = "E-mail ou senha incorretos"
            ),

            @ApiResponse(
                    responseCode = "403",
                    description = "Usuario inativo"
            ),

            @ApiResponse(
                    responseCode = "429",
                    description = "Limite de requisicoes excedido",
                    content = @Content
            ),

            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno inesperado"
            )
    })
    ResponseEntity<TokenResponse> login(LoginRequest request);

    @Operation(
            operationId = "registrarUsuario",
            summary = "Registrar novo usuario",
            description = """
                    Cria uma conta para acesso ao sistema.

                    O e-mail e o CPF devem ser unicos.

                    A senha e armazenada utilizando BCrypt.

                    Todo usuario registrado recebe inicialmente
                    o perfil VENDEDOR.

                    Nao e permitido escolher um perfil
                    administrativo durante o registro.
                    """,
            requestBody =
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                    required = true,
                    content = @Content(
                            mediaType = "application/json",
                            schema = @Schema(
                                    implementation = RegisterRequest.class
                            ),
                            examples = @ExampleObject(
                                    name = "Novo usuario",
                                    value = OpenApiExamples.REGISTER_REQUEST
                            )
                    )
            )
    )
    @ApiResponses({

            @ApiResponse(
                    responseCode = "201",
                    description = "Usuario registrado com sucesso",
                    content = @Content
            ),

            @ApiResponse(
                    responseCode = "400",
                    description = "Dados de registro invalidos"
            ),

            @ApiResponse(
                    responseCode = "409",
                    description = "E-mail ou CPF ja cadastrado"
            ),

            @ApiResponse(
                    responseCode = "429",
                    description = "Limite de requisicoes excedido",
                    content = @Content
            ),

            @ApiResponse(
                    responseCode = "500",
                    description = "Erro interno inesperado"
            )
    })
    ResponseEntity<Void> register(RegisterRequest request);
}
