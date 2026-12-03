package com.miguelsouza.pagamentos.config;

import feign.RequestInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

public class FeignClientInterceptorConfig {

    @Bean
    public RequestInterceptor requestInterceptor() {

        return template -> {

            var attributes = RequestContextHolder
                    .getRequestAttributes();

            if (attributes instanceof ServletRequestAttributes servlet) {

                String authorization = servlet.getRequest()
                        .getHeader("Authorization");

                if (authorization != null
                        && authorization.startsWith("Bearer ")) {

                    template.header("Authorization", authorization);
                }
            }
        };
    }
}