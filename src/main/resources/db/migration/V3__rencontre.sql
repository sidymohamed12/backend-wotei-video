-- Rencontres entre deux visiteurs anonymes. Aucun contenu, aucune adresse IP.
CREATE TABLE rencontre (
    id          UUID        NOT NULL,
    pays        VARCHAR(2)  NOT NULL,
    demarree_le TIMESTAMPTZ NOT NULL,
    terminee_le TIMESTAMPTZ,
    raison_fin  VARCHAR(20),
    CONSTRAINT pk_rencontre PRIMARY KEY (id),
    CONSTRAINT fk_rencontre_pays FOREIGN KEY (pays) REFERENCES politique_pays (code),
    CONSTRAINT ck_rencontre_fin CHECK ((terminee_le IS NULL) = (raison_fin IS NULL)),
    CONSTRAINT ck_rencontre_raison CHECK (
        raison_fin IN ('SUIVANT', 'ARRET', 'DECONNEXION', 'ECHEC_MEDIA', 'ERREUR_SERVEUR'))
);

CREATE INDEX idx_rencontre_pays ON rencontre (pays);
CREATE INDEX idx_rencontre_terminee_le ON rencontre (terminee_le);

CREATE TABLE participant_rencontre (
    rencontre_id UUID        NOT NULL,
    visiteur_id  UUID        NOT NULL,
    role         VARCHAR(10) NOT NULL,
    rejoint_le   TIMESTAMPTZ NOT NULL,
    quitte_le    TIMESTAMPTZ,
    CONSTRAINT pk_participant_rencontre PRIMARY KEY (rencontre_id, visiteur_id),
    CONSTRAINT fk_participant_rencontre_rencontre
        FOREIGN KEY (rencontre_id) REFERENCES rencontre (id) ON DELETE CASCADE,
    CONSTRAINT ck_participant_rencontre_role CHECK (role IN ('INITIATEUR', 'REPONDANT'))
);

-- Garde finale : un visiteur n'est jamais dans deux rencontres à la fois.
CREATE UNIQUE INDEX uk_participant_rencontre_actif
    ON participant_rencontre (visiteur_id) WHERE quitte_le IS NULL;
CREATE INDEX idx_participant_rencontre_visiteur
    ON participant_rencontre (visiteur_id, rejoint_le DESC);

GRANT SELECT, INSERT, UPDATE, DELETE ON rencontre, participant_rencontre TO ${app_role};
