package com.miguelsouza.pagamentos.config;

import feign.RequestInterceptor;
import feign.Retryer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;

public class JuntosSeFazConfig {

    @Bean
    public RequestInterceptor juntosSeFazInterceptor(
            @Value("${integrations.juntos-se-faz.token}")
            String token
    ) {

        return template -> {

            template.header(
                    "Authorization",
                    "Bearer " + token
            );
        };
    }

    @Bean
    public Retryer retryer() {
        return Retryer.NEVER_RETRY;
    }
}
