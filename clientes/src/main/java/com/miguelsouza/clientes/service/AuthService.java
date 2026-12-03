package com.miguelsouza.clientes.service;

import com.miguelsouza.clientes.dto.AuthDtos.LoginRequest;
import com.miguelsouza.clientes.dto.AuthDtos.RegisterRequest;
import com.miguelsouza.clientes.dto.AuthDtos.TokenResponse;
import com.miguelsouza.clientes.model.Cliente;
import com.miguelsouza.clientes.model.Role;
import com.miguelsouza.clientes.repository.ClientRepository;
import com.miguelsouza.clientes.security.TokenService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;
import java.util.Optional;

@Service
public class AuthService {

    private final ClientRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;

    // Hash fictício para mitigação de timing attack
    private final String dummyHash;

    public AuthService(ClientRepository repository,
                       PasswordEncoder passwordEncoder,
                       TokenService tokenService) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.dummyHash = passwordEncoder.encode("senha-ficticia-para-timing");
    }

    @Transactional
    public void register(RegisterRequest request) {
        String email = normalize(request.email());
        String cpf = request.cpf().replaceAll("\\D", "");

        if (repository.existsByEmail(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail já cadastrado");
        }

        if (repository.existsByCpf(cpf)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "CPF já cadastrado");
        }

        Cliente usuario = new Cliente();
        usuario.setNome(request.nome().trim());
        usuario.setCpf(cpf);
        usuario.setEmail(email);
        usuario.setSenha(passwordEncoder.encode(request.senha()));
        usuario.setTelefone(request.telefone());
        usuario.setRole(Role.VENDEDOR);
        usuario.setAtivo(true);

        try {
            repository.saveAndFlush(usuario);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "E-mail ou CPF já cadastrado");
        }
    }

    @Transactional(readOnly = true)
    public TokenResponse login(LoginRequest request) {
        String email = normalize(request.email());
        Optional<Cliente> usuarioOpt = repository.findByEmail(email);

        String hash = usuarioOpt.map(Cliente::getSenha).orElse(dummyHash);
        boolean senhaConfere = passwordEncoder.matches(request.senha(), hash);

        if (usuarioOpt.isEmpty() || !senhaConfere) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciais inválidas");
        }

        Cliente usuario = usuarioOpt.get();
        if (!usuario.isAtivo()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Usuário inativo");
        }

        String token = tokenService.generate(usuario);
        String roleName = usuario.getRole() != null ? usuario.getRole().name() : Role.VENDEDOR.name();

        return new TokenResponse(
                token,
                "Bearer",
                tokenService.expiresInSeconds(),
                usuario.getEmail(),
                roleName
        );
    }

    private static String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
