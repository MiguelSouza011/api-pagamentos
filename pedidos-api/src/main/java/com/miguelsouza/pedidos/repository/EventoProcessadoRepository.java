package com.miguelsouza.pedidos.repository;

import com.miguelsouza.pedidos.model.EventoProcessado;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface EventoProcessadoRepository
        extends JpaRepository<EventoProcessado, UUID> {

    @Modifying
    @Query(value = """
            INSERT INTO eventos_processados (
                event_id,
                event_type,
                aggregate_id,
                codigo_pedido,
                processado_em
            )
            VALUES (
                :eventId,
                :eventType,
                :aggregateId,
                :codigoPedido,
                CURRENT_TIMESTAMP
            )
            ON CONFLICT (event_id) DO NOTHING
            """, nativeQuery = true)
    int registrarEvento(

            @Param("eventId")
            UUID eventId,

            @Param("eventType")
            String eventType,

            @Param("aggregateId")
            UUID aggregateId,

            @Param("codigoPedido")
            Long codigoPedido
    );
}
