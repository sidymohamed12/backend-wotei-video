-- Visiteur anonyme : ni nom, ni e-mail, ni adresse IP.
CREATE TABLE visiteur (
    id                  UUID        NOT NULL,
    pays                VARCHAR(2)  NOT NULL,
    regles_version      VARCHAR(20) NOT NULL,
    regles_acceptees_le TIMESTAMPTZ NOT NULL,
    cree_le             TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_visiteur PRIMARY KEY (id),
    CONSTRAINT fk_visiteur_pays FOREIGN KEY (pays) REFERENCES politique_pays (code)
);

COMMENT ON COLUMN visiteur.regles_acceptees_le IS
    'Date où la personne a accepté les règles et déclaré avoir 18 ans ou plus';

CREATE INDEX idx_visiteur_pays ON visiteur (pays);

GRANT SELECT, INSERT, UPDATE, DELETE ON visiteur TO ${app_role};
