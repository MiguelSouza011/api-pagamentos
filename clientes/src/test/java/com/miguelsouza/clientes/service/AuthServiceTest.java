package com.miguelsouza.clientes.service;

import com.miguelsouza.clientes.dto.AuthDtos.LoginRequest;
import com.miguelsouza.clientes.dto.AuthDtos.RegisterRequest;
import com.miguelsouza.clientes.dto.AuthDtos.TokenResponse;
import com.miguelsouza.clientes.model.Cliente;
import com.miguelsouza.clientes.model.Role;
import com.miguelsouza.clientes.repository.ClientRepository;
import com.miguelsouza.clientes.security.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private ClientRepository repository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenService tokenService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        when(passwordEncoder.encode(any())).thenReturn("dummy_hash");
        authService = new AuthService(repository, passwordEncoder, tokenService);
    }

    @Test
    @DisplayName("Deve registrar novo usuário com sucesso e perfil padrão VENDEDOR")
    void deveRegistrarUsuarioComSucesso() {
        RegisterRequest request = new RegisterRequest(
                "Carlos Silva", "12345678901", "carlos@email.com", "senha1234", "11999999999");

        when(repository.existsByEmail("carlos@email.com")).thenReturn(false);
        when(repository.existsByCpf("12345678901")).thenReturn(false);
        when(passwordEncoder.encode("senha1234")).thenReturn("hash_senha1234");

        authService.register(request);

        ArgumentCaptor<Cliente> captor = ArgumentCaptor.forClass(Cliente.class);
        verify(repository).saveAndFlush(captor.capture());

        Cliente saved = captor.getValue();
        assertEquals("Carlos Silva", saved.getNome());
        assertEquals("12345678901", saved.getCpf());
        assertEquals("carlos@email.com", saved.getEmail());
        assertEquals("hash_senha1234", saved.getSenha());
        assertEquals(Role.VENDEDOR, saved.getRole());
        assertTrue(saved.isAtivo());
    }

    @Test
    @DisplayName("Deve lançar erro 409 se e-mail já estiver cadastrado")
    void deveFalharAoRegistrarEmailDuplicado() {
        RegisterRequest request = new RegisterRequest(
                "Carlos Silva", "12345678901", "carlos@email.com", "senha1234", "11999999999");

        when(repository.existsByEmail("carlos@email.com")).thenReturn(true);

        assertThrows(ResponseStatusException.class, () -> authService.register(request));
        verify(repository, never()).saveAndFlush(any());
    }

    @Test
    @DisplayName("Deve autenticar com sucesso e retornar token JWT")
    void deveAutenticarComSucesso() {
        LoginRequest request = new LoginRequest("carlos@email.com", "senha1234");
        Cliente cliente = new Cliente();
        cliente.setCodigo(10L);
        cliente.setNome("Carlos Silva");
        cliente.setEmail("carlos@email.com");
        cliente.setSenha("hash_senha1234");
        cliente.setRole(Role.ADMIN);
        cliente.setAtivo(true);

        when(repository.findByEmail("carlos@email.com")).thenReturn(Optional.of(cliente));
        when(passwordEncoder.matches("senha1234", "hash_senha1234")).thenReturn(true);
        when(tokenService.generate(cliente)).thenReturn("mocked.jwt.token");
        when(tokenService.expiresInSeconds()).thenReturn(3600L);

        TokenResponse response = authService.login(request);

        assertNotNull(response);
        assertEquals("mocked.jwt.token", response.token());
        assertEquals("Bearer", response.tipo());
        assertEquals("carlos@email.com", response.email());
        assertEquals("ADMIN", response.role());
    }

    @Test
    @DisplayName("Deve falhar no login com senha incorreta")
    void deveFalharLoginComSenhaIncorreta() {
        LoginRequest request = new LoginRequest("carlos@email.com", "senha_errada");
        Cliente cliente = new Cliente();
        cliente.setEmail("carlos@email.com");
        cliente.setSenha("hash_senha1234");
        cliente.setAtivo(true);

        when(repository.findByEmail("carlos@email.com")).thenReturn(Optional.of(cliente));
        when(passwordEncoder.matches(eq("senha_errada"), any())).thenReturn(false);

        assertThrows(ResponseStatusException.class, () -> authService.login(request));
    }
}