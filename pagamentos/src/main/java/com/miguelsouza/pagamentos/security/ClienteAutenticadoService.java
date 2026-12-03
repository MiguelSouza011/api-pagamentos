package com.miguelsouza.pagamentos.security;

import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
public class ClienteAutenticadoService {

    public Long obterCodigoCliente() {

        var authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwt)) {

            throw new BadCredentialsException(
                    "Usuário não autenticado"
            );
        }

        Object userId = jwt.getToken().getClaim("userId");

        if (!(userId instanceof Number numero)
                || numero.longValue() <= 0) {

            throw new BadCredentialsException(
                    "Identificador do usuário inválido"
            );
        }

        return numero.longValue();
    }
}
