-- Signaler coupe la rencontre : nouvelle raison de fin.
ALTER TABLE rencontre DROP CONSTRAINT ck_rencontre_raison;
ALTER TABLE rencontre ADD CONSTRAINT ck_rencontre_raison CHECK (
    raison_fin IN ('SUIVANT', 'ARRET', 'DECONNEXION', 'ECHEC_MEDIA', 'ERREUR_SERVEUR', 'SIGNALEMENT'));

-- Deux visiteurs qui ne se rencontreront plus. Une seule ligne par couple, plus petit identifiant d'abord.
CREATE TABLE blocage (
    visiteur_a UUID        NOT NULL,
    visiteur_b UUID        NOT NULL,
    cree_le    TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_blocage PRIMARY KEY (visiteur_a, visiteur_b),
    CONSTRAINT fk_blocage_a FOREIGN KEY (visiteur_a) REFERENCES visiteur (id) ON DELETE CASCADE,
    CONSTRAINT fk_blocage_b FOREIGN KEY (visiteur_b) REFERENCES visiteur (id) ON DELETE CASCADE,
    CONSTRAINT ck_blocage_ordre CHECK (visiteur_a < visiteur_b)
);

CREATE INDEX idx_blocage_b ON blocage (visiteur_b);

-- Sans clé étrangère vers visiteur ni rencontre : signalements et sanctions survivent à leur effacement.
CREATE TABLE signalement (
    id            UUID        NOT NULL,
    rencontre_id  UUID        NOT NULL,
    auteur_id     UUID        NOT NULL,
    cible_id      UUID        NOT NULL,
    motif         VARCHAR(20) NOT NULL,
    auteur_fiable BOOLEAN     NOT NULL,
    gel           BOOLEAN     NOT NULL,
    cree_le       TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_signalement PRIMARY KEY (id),
    CONSTRAINT uk_signalement_rencontre_auteur UNIQUE (rencontre_id, auteur_id),
    CONSTRAINT ck_signalement_motif CHECK (
        motif IN ('NUDITE', 'MINEUR', 'HARCELEMENT', 'HAINE', 'SPAM', 'CHANTAGE', 'AUTRE')),
    CONSTRAINT ck_signalement_autre_personne CHECK (auteur_id <> cible_id)
);

COMMENT ON COLUMN signalement.gel IS 'Motif grave : jamais supprimé par une purge automatique';

CREATE INDEX idx_signalement_cible ON signalement (cible_id, cree_le DESC);
CREATE INDEX idx_signalement_auteur ON signalement (auteur_id, cree_le DESC);
CREATE INDEX idx_signalement_cree_le ON signalement (cree_le);

-- Copie du chat au moment du signalement, faite par le serveur.
CREATE TABLE message_signale (
    signalement_id UUID         NOT NULL,
    rang           INTEGER      NOT NULL,
    auteur_id      UUID         NOT NULL,
    texte          VARCHAR(1000) NOT NULL,
    envoye_le      TIMESTAMPTZ  NOT NULL,
    CONSTRAINT pk_message_signale PRIMARY KEY (signalement_id, rang),
    CONSTRAINT fk_message_signale_signalement
        FOREIGN KEY (signalement_id) REFERENCES signalement (id) ON DELETE CASCADE
);

CREATE TABLE sanction (
    id          UUID        NOT NULL,
    visiteur_id UUID        NOT NULL,
    rang        INTEGER     NOT NULL,
    debut       TIMESTAMPTZ NOT NULL,
    fin         TIMESTAMPTZ NOT NULL,
    levee_le    TIMESTAMPTZ,
    CONSTRAINT pk_sanction PRIMARY KEY (id),
    CONSTRAINT ck_sanction_duree CHECK (fin > debut)
);

CREATE INDEX idx_sanction_visiteur ON sanction (visiteur_id, debut DESC);
CREATE INDEX idx_sanction_fin ON sanction (fin);

CREATE TABLE contestation (
    id          UUID          NOT NULL,
    sanction_id UUID          NOT NULL,
    texte       VARCHAR(1000) NOT NULL,
    statut      VARCHAR(20)   NOT NULL,
    cree_le     TIMESTAMPTZ   NOT NULL,
    CONSTRAINT pk_contestation PRIMARY KEY (id),
    CONSTRAINT uk_contestation_sanction UNIQUE (sanction_id),
    CONSTRAINT fk_contestation_sanction FOREIGN KEY (sanction_id) REFERENCES sanction (id) ON DELETE CASCADE,
    CONSTRAINT ck_contestation_statut CHECK (statut IN ('OUVERTE', 'MAINTENUE', 'ANNULEE'))
);

CREATE INDEX idx_contestation_ouverte ON contestation (cree_le) WHERE statut = 'OUVERTE';

GRANT SELECT, INSERT, UPDATE, DELETE
    ON blocage, signalement, message_signale, sanction, contestation TO ${app_role};
