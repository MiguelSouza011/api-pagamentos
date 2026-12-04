package com.miguelsouza.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.ReactiveJwtAuthenticationConverter;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.security.web.server.context.NoOpServerSecurityContextRepository;
import org.springframework.security.web.server.savedrequest.NoOpServerRequestCache;
import reactor.core.publisher.Flux;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Configuration
@EnableWebFluxSecurity
public class GatewaySecurityConfig {

    private static final String ADMIN = "ADMIN";
    private static final String GERENTE = "GERENTE";
    private static final String VENDEDOR = "VENDEDOR";

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(
            ServerHttpSecurity http
    ) {

        return http

                // API REST Stateless
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable)
                .logout(ServerHttpSecurity.LogoutSpec::disable)

                .securityContextRepository(
                        NoOpServerSecurityContextRepository.getInstance()
                )

                .requestCache(cache -> cache.requestCache(
                        NoOpServerRequestCache.getInstance()
                ))

                .authorizeExchange(exchanges -> exchanges

                        // =====================================
                        // SWAGGER / OPENAPI
                        // =====================================

                        .pathMatchers(
                                HttpMethod.GET,
                                "/swagger-ui.html",
                                "/swagger-ui/**",
                                "/webjars/**",
                                "/v3/api-docs",
                                "/v3/api-docs/**",
                                "/docs/clientes",
                                "/docs/produtos",
                                "/docs/pedidos",
                                "/docs/pagamentos"
                        ).permitAll()

                        // =====================================
                        // AUTENTICACAO
                        // =====================================

                        .pathMatchers(
                                HttpMethod.POST,
                                "/auth/login",
                                "/auth/register"
                        ).permitAll()

                        // =====================================
                        // ACTUATOR
                        // =====================================

                        .pathMatchers(
                                HttpMethod.GET,
                                "/actuator/health",
                                "/actuator/health/**"
                        ).permitAll()

                        .pathMatchers("/actuator/**")
                        .hasRole(ADMIN)

                        // =====================================
                        // PAGAMENTOS - SANDBOX
                        // =====================================

                        .pathMatchers(
                                HttpMethod.POST,
                                "/pagamentos/sandbox/*/aprovar",
                                "/pagamentos/sandbox/*/recusar",
                                "/pagamentos/sandbox/*/cancelar"
                        ).hasRole(ADMIN)

                        // =====================================
                        // PAGAMENTOS
                        // =====================================

                        .pathMatchers(
                                HttpMethod.POST,
                                "/pagamentos"
                        ).hasAnyRole(VENDEDOR, GERENTE, ADMIN)

                        .pathMatchers(
                                HttpMethod.GET,
                                "/pagamentos/*"
                        ).hasAnyRole(VENDEDOR, GERENTE, ADMIN)

                        // =====================================
                        // PRODUTOS
                        // =====================================

                        .pathMatchers(
                                HttpMethod.GET,
                                "/produtos",
                                "/produtos/**"
                        ).hasAnyRole(VENDEDOR, GERENTE, ADMIN)

                        .pathMatchers(
                                HttpMethod.POST,
                                "/produtos",
                                "/produtos/**"
                        ).hasRole(ADMIN)

                        .pathMatchers(
                                HttpMethod.PUT,
                                "/produtos/**"
                        ).hasRole(ADMIN)

                        .pathMatchers(
                                HttpMethod.DELETE,
                                "/produtos/**"
                        ).hasRole(ADMIN)

                        // =====================================
                        // CLIENTES
                        // =====================================

                        .pathMatchers(
                                HttpMethod.GET,
                                "/clientes",
                                "/clientes/**"
                        ).hasAnyRole(VENDEDOR, GERENTE, ADMIN)

                        .pathMatchers(
                                HttpMethod.POST,
                                "/clientes",
                                "/clientes/**"
                        ).hasAnyRole(VENDEDOR, GERENTE, ADMIN)

                        .pathMatchers(
                                HttpMethod.PUT,
                                "/clientes/**"
                        ).hasAnyRole(GERENTE, ADMIN)

                        .pathMatchers(
                                HttpMethod.PATCH,
                                "/clientes/**"
                        ).hasAnyRole(GERENTE, ADMIN)

                        .pathMatchers(
                                HttpMethod.DELETE,
                                "/clientes/**"
                        ).hasRole(ADMIN)

                        // =====================================
                        // PEDIDOS
                        // =====================================

                        .pathMatchers(
                                HttpMethod.POST,
                                "/pedidos"
                        ).hasAnyRole(VENDEDOR, GERENTE, ADMIN)

                        .pathMatchers(
                                HttpMethod.GET,
                                "/pedidos/*",
                                "/pedidos/*/pagamento"
                        ).hasAnyRole(VENDEDOR, GERENTE, ADMIN)

                        // Deny by default
                        .anyExchange().denyAll()
                )

                // =====================================
                // OAUTH2 RESOURCE SERVER
                // =====================================

                .oauth2ResourceServer(oauth -> oauth
                        .jwt(jwt -> jwt
                                .jwtAuthenticationConverter(
                                        jwtAuthenticationConverter()
                                )
                        )
                )

                .build();
    }

    @Bean
    public ReactiveJwtDecoder reactiveJwtDecoder(

            @Value("${security.jwt.secret}")
            String secret,

            @Value("${security.jwt.issuer}")
            String issuer
    ) {

        if (secret == null || secret.isBlank()) {

            throw new IllegalStateException(
                    "A variavel JWT_SECRET deve ser configurada"
            );
        }

        byte[] secretBytes =
                secret.getBytes(StandardCharsets.UTF_8);

        if (secretBytes.length < 32) {

            throw new IllegalStateException(
                    "JWT_SECRET deve possuir no minimo 32 bytes"
            );
        }

        if (issuer == null || issuer.isBlank()) {

            throw new IllegalStateException(
                    "JWT_ISSUER deve ser configurado"
            );
        }

        SecretKey key = new SecretKeySpec(
                secretBytes,
                "HmacSHA256"
        );

        NimbusReactiveJwtDecoder decoder =
                NimbusReactiveJwtDecoder
                        .withSecretKey(key)
                        .macAlgorithm(MacAlgorithm.HS256)
                        .build();

        decoder.setJwtValidator(
                JwtValidators.createDefaultWithIssuer(issuer)
        );

        return decoder;
    }

    private ReactiveJwtAuthenticationConverter
    jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName("roles");

        authoritiesConverter.setAuthorityPrefix("ROLE_");

        ReactiveJwtAuthenticationConverter converter =
                new ReactiveJwtAuthenticationConverter();

        converter.setJwtGrantedAuthoritiesConverter(
                jwt -> Flux.fromIterable(
                        authoritiesConverter.convert(jwt)
                )
        );

        return converter;
    }
}