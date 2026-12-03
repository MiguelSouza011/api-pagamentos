package com.miguelsouza.clientes.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record LoginRequest(
            @NotBlank(message = "E-mail é obrigatório")
            @Email(message = "E-mail inválido")
            String email,

            @NotBlank(message = "Senha é obrigatória")
            String senha) {
    }

    public record RegisterRequest(
            @NotBlank(message = "Nome é obrigatório")
            @Size(max = 150, message = "Nome deve ter no máximo 150 caracteres")
            String nome,

            @NotBlank(message = "CPF é obrigatório")
            String cpf,

            @NotBlank(message = "E-mail é obrigatório")
            @Email(message = "E-mail inválido")
            @Size(max = 254)
            String email,

            @NotBlank(message = "Senha é obrigatória")
            @Size(min = 6, max = 72, message = "Senha deve ter entre 6 e 72 caracteres")
            String senha,

            String telefone) {
    }

    public record TokenResponse(
            String token,
            String tipo,
            long expiraEmSegundos,
            String email,
            String role) {
    }
}
