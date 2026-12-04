CREATE TABLE outbox_events (

                               id UUID PRIMARY KEY,

                               aggregate_id UUID NOT NULL,

                               aggregate_type VARCHAR(50) NOT NULL,

                               event_type VARCHAR(100) NOT NULL,

                               topic VARCHAR(100) NOT NULL,

                               payload TEXT NOT NULL,

                               status VARCHAR(20) NOT NULL DEFAULT 'PENDENTE',

                               tentativas INTEGER NOT NULL DEFAULT 0,

                               criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                               publicado_em TIMESTAMPTZ,

                               proxima_tentativa_em TIMESTAMPTZ,

                               ultimo_erro VARCHAR(500),

                               version BIGINT NOT NULL DEFAULT 0,

                               CONSTRAINT uk_outbox_aggregate_event
                                   UNIQUE (aggregate_id, event_type),

                               CONSTRAINT ck_outbox_status
                                   CHECK (
                                       status IN (
                                                  'PENDENTE',
                                                  'PUBLICADO',
                                                  'FALHA'
                                           )
                                       ),

                               CONSTRAINT ck_outbox_tentativas
                                   CHECK (tentativas >= 0)
);

CREATE INDEX idx_outbox_pendente
    ON outbox_events (
                      proxima_tentativa_em,
                      criado_em
        )
    WHERE status = 'PENDENTE';