CREATE TABLE pagamentos (

                            id UUID PRIMARY KEY,

                            codigo_pedido BIGINT NOT NULL,

                            codigo_cliente BIGINT NOT NULL,

                            valor NUMERIC(16,2) NOT NULL,

                            moeda VARCHAR(3) NOT NULL DEFAULT 'BRL',

                            status VARCHAR(30) NOT NULL,

                            tipo_pagamento VARCHAR(20) NOT NULL,

                            provedor VARCHAR(50) NOT NULL,

                            id_externo VARCHAR(150),

                            chave_idempotencia VARCHAR(100) NOT NULL,

                            hash_requisicao VARCHAR(64) NOT NULL,

                            codigo_pix TEXT,

                            codigo_erro VARCHAR(100),

                            mensagem_erro VARCHAR(500),

                            criado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                            atualizado_em TIMESTAMPTZ NOT NULL DEFAULT NOW(),

                            aprovado_em TIMESTAMPTZ,

                            version BIGINT NOT NULL DEFAULT 0,

                            CONSTRAINT uk_pagamento_idempotencia
                                UNIQUE (chave_idempotencia),

                            CONSTRAINT uk_pagamento_id_externo
                                UNIQUE (id_externo),

                            CONSTRAINT ck_pagamento_valor
                                CHECK (valor > 0),

                            CONSTRAINT ck_pagamento_moeda
                                CHECK (moeda = 'BRL'),

                            CONSTRAINT ck_pagamento_tipo
                                CHECK (tipo_pagamento IN ('PIX')),

                            CONSTRAINT ck_pagamento_status
                                CHECK (
                                    status IN (
                                               'CRIADO',
                                               'PROCESSANDO',
                                               'PENDENTE',
                                               'APROVADO',
                                               'RECUSADO',
                                               'CANCELADO',
                                               'ERRO_INTEGRACAO',
                                               'INDETERMINADO'
                                        )
                                    )
);

CREATE UNIQUE INDEX uk_pagamento_ativo_pedido
    ON pagamentos (codigo_pedido)
    WHERE status IN (
        'CRIADO',
        'PROCESSANDO',
        'PENDENTE',
        'APROVADO',
        'INDETERMINADO'
    );

CREATE INDEX idx_pagamento_cliente
    ON pagamentos (codigo_cliente);

CREATE INDEX idx_pagamento_pedido
    ON pagamentos (codigo_pedido);