package com.miguelsouza.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import reactor.core.publisher.Flux;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Configuration
@EnableWebFluxSecurity
public class GatewaySecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        return http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)

                .authorizeExchange(exchanges -> exchanges
                        // Rotas públicas de autenticação
                        .pathMatchers(HttpMethod.POST, "/auth/login", "/auth/register").permitAll()
                        .pathMatchers("/auth/**").permitAll()

                        // Actuator / Health
                        .pathMatchers("/actuator/**").permitAll()

                        // Produtos
                        .pathMatchers(HttpMethod.GET, "/produtos/**")
                        .hasAnyRole("VENDEDOR", "GERENTE", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/produtos/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/produtos/**").hasRole("ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/produtos/**").hasRole("ADMIN")

                        // Clientes
                        .pathMatchers(HttpMethod.GET, "/clientes/**")
                        .hasAnyRole("VENDEDOR", "GERENTE", "ADMIN")
                        .pathMatchers(HttpMethod.POST, "/clientes/**")
                        .hasAnyRole("VENDEDOR", "GERENTE", "ADMIN")
                        .pathMatchers(HttpMethod.PUT, "/clientes/**")
                        .hasAnyRole("GERENTE", "ADMIN")
                        .pathMatchers(HttpMethod.PATCH, "/clientes/**")
                        .hasAnyRole("GERENTE", "ADMIN")
                        .pathMatchers(HttpMethod.DELETE, "/clientes/**").hasRole("ADMIN")

                        // Pedidos
                        .pathMatchers(HttpMethod.POST, "/pedidos/**")
                        .hasAnyRole("VENDEDOR", "GERENTE", "ADMIN")
                        .pathMatchers(HttpMethod.GET, "/pedidos/**")
                        .hasAnyRole("GERENTE", "ADMIN")

                        // Qualquer outra rota precisa de autenticação
                        .anyExchange().authenticated()
                )

                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                )

                .build();
    }

    @Bean
    public ReactiveJwtDecoder reactiveJwtDecoder(
            @Value("${security.jwt.secret:minha-chave-secreta-super-segura-icompras-2026-jwt-token-32bytes}") String secret,
            @Value("${security.jwt.issuer:icompras-auth}") String issuer) {

        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException("security.jwt.secret deve ter no mínimo 32 bytes");
        }

        SecretKey key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");

        NimbusReactiveJwtDecoder decoder = NimbusReactiveJwtDecoder
                .withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(issuer)));

        return decoder;
    }

    private ReactiveJwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter authoritiesConverter = new JwtGrantedAuthoritiesConverter();
        authoritiesConverter.setAuthoritiesClaimName("roles");
        authoritiesConverter.setAuthorityPrefix("ROLE_");

        ReactiveJwtAuthenticationConverter converter = new ReactiveJwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(
                jwt -> Flux.fromIterable(authoritiesConverter.convert(jwt)));
        return converter;
    }
}