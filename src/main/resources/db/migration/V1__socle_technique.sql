-- Verrous des tâches planifiées (ShedLock)
CREATE TABLE shedlock (
    name       VARCHAR(64)  NOT NULL,
    lock_until TIMESTAMP    NOT NULL,
    locked_at  TIMESTAMP    NOT NULL,
    locked_by  VARCHAR(255) NOT NULL,
    CONSTRAINT pk_shedlock PRIMARY KEY (name)
);

-- Rejeu sans double effet des POST portant l'en-tête Idempotency-Key
CREATE TABLE idempotency_key (
    id              BIGINT GENERATED ALWAYS AS IDENTITY,
    user_id         UUID         NOT NULL,
    idempotency_key VARCHAR(100) NOT NULL,
    request_hash    CHAR(64)     NOT NULL,
    status          VARCHAR(20)  NOT NULL,
    response_status INTEGER,
    response_body   TEXT,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT pk_idempotency_key PRIMARY KEY (id),
    CONSTRAINT uk_idempotency_key_user_key UNIQUE (user_id, idempotency_key),
    CONSTRAINT ck_idempotency_key_status CHECK (status IN ('IN_PROGRESS', 'COMPLETED'))
);

CREATE INDEX idx_idempotency_key_expires_at ON idempotency_key (expires_at);

-- Événements déjà traités par chaque consommateur
CREATE TABLE processed_event (
    consumer     VARCHAR(100) NOT NULL,
    event_id     UUID         NOT NULL,
    processed_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT pk_processed_event PRIMARY KEY (consumer, event_id)
);

CREATE INDEX idx_processed_event_processed_at ON processed_event (processed_at);

GRANT SELECT, INSERT, UPDATE ON shedlock TO ${app_role};
GRANT SELECT, INSERT, UPDATE, DELETE ON idempotency_key TO ${app_role};
GRANT SELECT, INSERT, DELETE ON processed_event TO ${app_role};
