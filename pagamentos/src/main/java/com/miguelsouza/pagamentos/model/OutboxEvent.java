package com.miguelsouza.pagamentos.model;

import com.miguelsouza.pagamentos.model.enums.StatusOutbox;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(
        name = "outbox_events",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_outbox_aggregate_event",
                        columnNames = {
                                "aggregate_id",
                                "event_type"
                        }
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class OutboxEvent {

    @Id
    private UUID id;

    @Column(name = "aggregate_id", nullable = false)
    private UUID aggregateId;

    @Column(name = "aggregate_type", nullable = false, length = 50)
    private String aggregateType;

    @Column(name = "event_type", nullable = false, length = 100)
    private String eventType;

    @Column(nullable = false, length = 100)
    private String topic;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String payload;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusOutbox status = StatusOutbox.PENDENTE;

    @Column(nullable = false)
    private Integer tentativas = 0;

    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @Column(name = "publicado_em")
    private Instant publicadoEm;

    @Column(name = "proxima_tentativa_em", nullable = false)
    private Instant proximaTentativaEm;

    @Column(name = "ultimo_erro", length = 500)
    private String ultimoErro;

    @Version
    @Column(nullable = false)
    private Long version;

    @PrePersist
    public void prePersist() {

        Instant agora = Instant.now();

        if (id == null) {
            id = UUID.randomUUID();
        }

        if (criadoEm == null) {
            criadoEm = agora;
        }

        if (proximaTentativaEm == null) {
            proximaTentativaEm = agora;
        }
    }
}
