package com.miguelsouza.pedidos.config;

import feign.RequestInterceptor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

@Slf4j
public class FeignClientInterceptorConfig {

    @Bean
    public RequestInterceptor requestInterceptor() {

        return template -> {

            var authentication = SecurityContextHolder
                    .getContext()
                    .getAuthentication();

            if (authentication instanceof JwtAuthenticationToken jwt
                    && jwt.isAuthenticated()) {

                template.header(
                        "Authorization",
                        "Bearer " + jwt.getToken().getTokenValue()
                );

                log.debug(
                        "JWT encaminhado para requisicao Feign: {}",
                        template.url()
                );

            } else {

                log.warn(
                        "Contexto JWT indisponivel para requisicao Feign: {}",
                        template.url()
                );
            }
        };
    }
}