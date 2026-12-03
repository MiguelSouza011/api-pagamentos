package com.miguelsouza.pedidos.repository;

import com.miguelsouza.pedidos.model.Pedido;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {

    Optional<Pedido> findByCodigoAndCodigoCliente(
            Long codigo,
            Long codigoCliente
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            SELECT p
            FROM Pedido p
            WHERE p.codigo = :codigo
            """)
    Optional<Pedido> buscarParaAtualizacao(
            @Param("codigo") Long codigo
    );
}
