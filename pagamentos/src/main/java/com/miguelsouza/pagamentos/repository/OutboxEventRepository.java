package com.miguelsouza.pagamentos.repository;

import com.miguelsouza.pagamentos.model.OutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OutboxEventRepository
        extends JpaRepository<OutboxEvent, UUID> {

    @Query(value = """
            SELECT *
            FROM outbox_events
            WHERE status = 'PENDENTE'
            AND proxima_tentativa_em <= CURRENT_TIMESTAMP
            ORDER BY proxima_tentativa_em, criado_em, id
            LIMIT 1
            FOR UPDATE SKIP LOCKED
            """, nativeQuery = true)
    Optional<OutboxEvent> buscarProximoEvento();

    boolean existsByAggregateIdAndEventType(
            UUID aggregateId,
            String eventType
    );

    List<OutboxEvent> findAllByAggregateIdAndEventType(
            UUID aggregateId,
            String eventType
    );
}