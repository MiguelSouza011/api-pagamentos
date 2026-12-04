package com.miguelsouza.clientes.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    @Schema(description = "Credenciais para autenticacao")
    public record LoginRequest(

            @NotBlank(message = "E-mail é obrigatório")
            @Email(message = "E-mail inválido")
            @Schema(
                    description = "E-mail cadastrado",
                    example = "avaliador@example.com",
                    requiredMode = Schema.RequiredMode.REQUIRED
            )
            String email,

            @NotBlank(message = "Senha é obrigatória")
            @Schema(
                    description = "Senha do usuario",
                    example = "Teste@123456",
                    format = "password",
                    accessMode = Schema.AccessMode.WRITE_ONLY,
                    requiredMode = Schema.RequiredMode.REQUIRED
            )
            String senha
    ) {
    }

    @Schema(description = "Dados para registro de um novo usuario")
    public record RegisterRequest(

            @NotBlank(message = "Nome é obrigatório")
            @Size(max = 150)
            @Schema(
                    description = "Nome completo",
                    example = "Usuario Avaliador",
                    maxLength = 150,
                    requiredMode = Schema.RequiredMode.REQUIRED
            )
            String nome,

            @NotBlank(message = "CPF é obrigatório")
            @Schema(
                    description = "CPF do usuario",
                    example = "12345678909",
                    requiredMode = Schema.RequiredMode.REQUIRED
            )
            String cpf,

            @NotBlank(message = "E-mail é obrigatório")
            @Email(message = "E-mail inválido")
            @Size(max = 254)
            @Schema(
                    description = "E-mail unico do usuario",
                    example = "avaliador@example.com",
                    maxLength = 254,
                    requiredMode = Schema.RequiredMode.REQUIRED
            )
            String email,

            @NotBlank(message = "Senha é obrigatória")
            @Size(min = 6, max = 72)
            @Schema(
                    description = "Senha entre 6 e 72 caracteres",
                    example = "Teste@123456",
                    format = "password",
                    minLength = 6,
                    maxLength = 72,
                    accessMode = Schema.AccessMode.WRITE_ONLY,
                    requiredMode = Schema.RequiredMode.REQUIRED
            )
            String senha,

            @Schema(
                    description = "Telefone para contato",
                    example = "11999990000"
            )
            String telefone
    ) {
    }

    @Schema(description = "Resposta de autenticacao bem-sucedida")
    public record TokenResponse(

            @Schema(
                    description = "Token JWT de acesso",
                    example = "JWT_EXEMPLO_NAO_UTILIZAVEL"
            )
            String token,

            @Schema(
                    description = "Tipo de autenticacao",
                    example = "Bearer"
            )
            String tipo,

            @Schema(
                    description = "Tempo de validade do token em segundos",
                    example = "3600"
            )
            long expiraEmSegundos,

            @Schema(
                    description = "E-mail do usuario autenticado",
                    example = "avaliador@example.com"
            )
            String email,

            @Schema(
                    description = "Perfil de acesso do usuario",
                    example = "VENDEDOR",
                    allowableValues = {
                            "VENDEDOR",
                            "GERENTE",
                            "ADMIN"
                    }
            )
            String role
    ) {
    }
}
