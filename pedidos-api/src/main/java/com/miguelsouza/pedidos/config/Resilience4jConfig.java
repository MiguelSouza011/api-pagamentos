package com.miguelsouza.pedidos.config;

import org.springframework.cloud.circuitbreaker.resilience4j.Resilience4JCircuitBreakerFactory;
import org.springframework.cloud.client.circuitbreaker.Customizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.concurrent.DelegatingSecurityContextExecutorService;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Configuration
public class Resilience4jConfig {

    @Bean(destroyMethod = "shutdown")
    public ExecutorService circuitBreakerExecutor() {

        return new DelegatingSecurityContextExecutorService(
                Executors.newFixedThreadPool(10)
        );
    }

    @Bean
    public Customizer<Resilience4JCircuitBreakerFactory>
    resilience4jCustomizer(
            ExecutorService circuitBreakerExecutor
    ) {

        return factory -> factory.configureExecutorService(
                circuitBreakerExecutor
        );
    }
}
