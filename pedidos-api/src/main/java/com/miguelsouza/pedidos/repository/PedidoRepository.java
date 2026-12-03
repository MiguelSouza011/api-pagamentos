package com.miguelsouza.pedidos.repository;

import com.miguelsouza.pedidos.model.Pedido;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    Optional<Pedido> findByCodigoAndCodigoCliente(
            Long codigo,
            Long codigoCliente
    );
}
