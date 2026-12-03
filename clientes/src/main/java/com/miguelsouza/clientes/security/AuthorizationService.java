package com.miguelsouza.clientes.security;

import com.miguelsouza.clientes.model.Cliente;
import com.miguelsouza.clientes.repository.ClientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthorizationService implements UserDetailsService {

    private final ClientRepository repository;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Cliente cliente = repository.findByEmail(username)
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado: " + username));

        String role = cliente.getRole() != null ? cliente.getRole().name() : "VENDEDOR";
        String roleWithPrefix = role.startsWith("ROLE_") ? role : "ROLE_" + role;

        return User.builder()
                .username(cliente.getEmail())
                .password(cliente.getSenha() != null ? cliente.getSenha() : "")
                .authorities(List.of(new SimpleGrantedAuthority(roleWithPrefix)))
                .disabled(!cliente.isAtivo())
                .build();
    }
}
