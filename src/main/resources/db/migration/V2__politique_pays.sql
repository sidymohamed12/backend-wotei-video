-- Règles propres à chaque pays. Seul le Sénégal est ouvert au départ.
CREATE TABLE politique_pays (
    code                       VARCHAR(2)   NOT NULL,
    nom                        VARCHAR(100) NOT NULL,
    actif                      BOOLEAN      NOT NULL DEFAULT FALSE,
    langues                    VARCHAR(5)[] NOT NULL,
    retention_rencontres_jours INTEGER      NOT NULL,
    retention_journal_jours    INTEGER      NOT NULL,
    contact_autorites          TEXT,
    CONSTRAINT pk_politique_pays PRIMARY KEY (code),
    CONSTRAINT ck_politique_pays_code CHECK (code ~ '^[A-Z]{2}$'),
    CONSTRAINT ck_politique_pays_retentions
        CHECK (retention_rencontres_jours > 0 AND retention_journal_jours > 0)
);

-- Durées proposées par l'ADR 0008 (6 et 12 mois), à confirmer par un juriste.
INSERT INTO politique_pays
    (code, nom, actif, langues, retention_rencontres_jours, retention_journal_jours, contact_autorites)
VALUES
    ('SN', 'Sénégal', TRUE, ARRAY['fr', 'wo'], 180, 365, 'https://signalementcyber.dgpn.sn/');

GRANT SELECT ON politique_pays TO ${app_role};
