-- V3 - outbox: o evento grava na mesma transacao do dado (DECISOES.md, "Outbox + Inbox").
-- Nao e append-only: o publisher preenche published_at.

CREATE TABLE outbox (
    id              UUID         NOT NULL,
    aggregate_type  VARCHAR(50)  NOT NULL,
    -- Sem FK: o agregado pode ser de qualquer tabela.
    aggregate_id    UUID         NOT NULL,
    event_type      VARCHAR(100) NOT NULL,
    payload         JSONB        NOT NULL,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    published_at    TIMESTAMPTZ,

    CONSTRAINT outbox_pkey PRIMARY KEY (id),
    CONSTRAINT outbox_aggregate_type_not_blank_check CHECK (aggregate_type ~ '\S'),
    CONSTRAINT outbox_event_type_not_blank_check CHECK (event_type ~ '\S'),
    CONSTRAINT outbox_payload_object_check CHECK (jsonb_typeof(payload) = 'object')
);

-- Parcial: o publisher so busca pendentes; linha publicada nunca e lida pelo indice.
CREATE INDEX outbox_pending_idx ON outbox (created_at) WHERE published_at IS NULL;
