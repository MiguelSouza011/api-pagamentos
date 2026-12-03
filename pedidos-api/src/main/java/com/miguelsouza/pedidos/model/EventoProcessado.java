package com.miguelsouza.pedidos.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "eventos_processados")
@Getter
@NoArgsConstructor
public class EventoProcessado {

    @Id
    @Column(name = "event_id")
    private UUID eventId;

    @Column(
            name = "event_type",
            nullable = false,
            length = 100
    )
    private String eventType;

    @Column(name = "aggregate_id", nullable = false)
    private UUID aggregateId;

    @Column(name = "codigo_pedido", nullable = false)
    private Long codigoPedido;

    @Column(
            name = "processado_em",
            nullable = false,
            updatable = false
    )
    private Instant processadoEm;
}
