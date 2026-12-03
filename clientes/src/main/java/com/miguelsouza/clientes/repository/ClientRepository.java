package com.miguelsouza.clientes.repository;

import com.miguelsouza.clientes.model.Cliente;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ClientRepository extends JpaRepository<Cliente, Long> {

    boolean existsByCpf(String cpf);

    boolean existsByEmail(String email);

    List<Cliente> findAllByAtivoTrue();

    Optional<Cliente> findByCodigoAndAtivoTrue(Long codigo);

    Optional<Cliente> findByEmail(String email);

    Optional<Cliente> findByEmailAndAtivoTrue(String email);
}
