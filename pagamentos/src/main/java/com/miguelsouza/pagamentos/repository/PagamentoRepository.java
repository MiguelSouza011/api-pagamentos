package com.miguelsouza.pagamentos.repository;

import com.miguelsouza.pagamentos.model.Pagamento;
import com.miguelsouza.pagamentos.model.enums.StatusPagamento;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PagamentoRepository
        extends JpaRepository<Pagamento, UUID> {

    Optional<Pagamento> findByIdExterno(String idExterno);

    Optional<Pagamento> findByChaveIdempotencia(
            String chaveIdempotencia
    );

    Optional<Pagamento> findByIdAndCodigoCliente(
            UUID id,
            Long codigoCliente
    );

    List<Pagamento> findAllByCodigoPedido(Long codigoPedido);

    boolean existsByCodigoPedidoAndStatusIn(
            Long codigoPedido,
            Collection<StatusPagamento> status
    );

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
        SELECT p FROM Pagamento p
        WHERE p.id = :id
        AND p.codigoCliente = :codigoCliente
        """)
    Optional<Pagamento> buscarParaAtualizacao(
            @Param("id") UUID id,
            @Param("codigoCliente") Long codigoCliente
    );
}
