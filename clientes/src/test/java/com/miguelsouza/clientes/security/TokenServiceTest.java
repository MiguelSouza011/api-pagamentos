package com.miguelsouza.clientes.security;

import com.auth0.jwt.interfaces.DecodedJWT;
import com.miguelsouza.clientes.model.Cliente;
import com.miguelsouza.clientes.model.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class TokenServiceTest {

    private TokenService tokenService;
    private static final String SECRET = "chave-secreta-de-testes-com-mais-de-32-bytes-123456";
    private static final String ISSUER = "icompras-auth";

    @BeforeEach
    void setUp() {
        tokenService = new TokenService(SECRET, ISSUER, 60);
    }

    @Test
    @DisplayName("Deve gerar token JWT com subject, claims de roles e issuer válidos")
    void deveGerarEValidarTokenComSucesso() {
        Cliente cliente = new Cliente();
        cliente.setCodigo(1L);
        cliente.setNome("Maria Silva");
        cliente.setEmail("maria@email.com");
        cliente.setRole(Role.ADMIN);

        String token = tokenService.generate(cliente);
        assertNotNull(token);
        assertFalse(token.isBlank());

        Optional<DecodedJWT> decoded = tokenService.validate(token);
        assertTrue(decoded.isPresent());
        assertEquals("maria@email.com", decoded.get().getSubject());
        assertEquals(ISSUER, decoded.get().getIssuer());
        assertTrue(decoded.get().getClaim("roles").asList(String.class).contains("ADMIN"));
        assertEquals("Maria Silva", decoded.get().getClaim("nome").asString());
    }

    @Test
    @DisplayName("Deve rejeitar token adulterado ou inválido")
    void deveRejeitarTokenInvalido() {
        Optional<DecodedJWT> decoded = tokenService.validate("token.invalido.falso");
        assertTrue(decoded.isEmpty());
    }
}