package com.miguelsouza.pedidos.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ClienteAutenticadoService {

    public Long obterCodigoCliente() {

        var authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwt)
                || !authentication.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Cliente nao autenticado"
            );
        }

        Object userId = jwt.getToken().getClaim("userId");

        if (!(userId instanceof Number numero)
                || numero.longValue() <= 0) {

            throw new AccessDeniedException(
                    "Identidade do cliente invalida"
            );
        }

        return numero.longValue();
    }

    public String obterAuthorizationHeader() {

        var authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwt)
                || !jwt.isAuthenticated()) {

            throw new AccessDeniedException(
                    "Usuario nao autenticado"
            );
        }

        return "Bearer " + jwt.getToken().getTokenValue();
    }
}
