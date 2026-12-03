package com.miguelsouza.clientes.security;

import com.auth0.jwt.JWT;
import com.auth0.jwt.JWTVerifier;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import com.miguelsouza.clientes.model.Cliente;
import com.miguelsouza.clientes.model.Role;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class TokenService {

    private static final Logger log = LoggerFactory.getLogger(TokenService.class);
    private static final int MIN_SECRET_BYTES = 32;

    private final Algorithm algorithm;
    private final JWTVerifier verifier;
    private final String issuer;
    private final Duration expiration;

    public TokenService(
            @Value("${security.jwt.secret:minha-chave-secreta-super-segura-icompras-2026-jwt-token-32bytes}") String secret,
            @Value("${security.jwt.issuer:icompras-auth}") String issuer,
            @Value("${security.jwt.expiration-minutes:60}") long expirationMinutes) {

        if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < MIN_SECRET_BYTES) {
            throw new IllegalStateException(
                    "security.jwt.secret deve ter no mínimo " + MIN_SECRET_BYTES + " bytes");
        }

        this.algorithm = Algorithm.HMAC256(secret);
        this.issuer = issuer;
        this.expiration = Duration.ofMinutes(expirationMinutes);
        this.verifier = JWT.require(algorithm).withIssuer(issuer).build();
    }

    public String generate(Cliente usuario) {
        Instant now = Instant.now();
        String roleName = usuario.getRole() != null ? usuario.getRole().name() : Role.VENDEDOR.name();

        return JWT.create()
                .withIssuer(issuer)
                .withSubject(usuario.getEmail())
                .withClaim("userId", usuario.getCodigo())
                .withClaim("nome", usuario.getNome())
                .withClaim("roles", List.of(roleName))
                .withIssuedAt(now)
                .withExpiresAt(now.plus(expiration))
                .sign(algorithm);
    }

    public long expiresInSeconds() {
        return expiration.toSeconds();
    }

    public Optional<DecodedJWT> validate(String token) {
        try {
            return Optional.of(verifier.verify(token));
        } catch (JWTVerificationException ex) {
            log.debug("JWT rejeitado: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}
