-- Bannissement prononcé ou levé à la main par l'administrateur.
ALTER TABLE sanction
    ADD COLUMN par_admin  BOOLEAN NOT NULL DEFAULT FALSE,
    ADD COLUMN note       VARCHAR(1000),
    ADD COLUMN note_levee VARCHAR(1000);
CREATE INDEX idx_sanction_debut ON sanction (debut DESC);

CREATE INDEX idx_contestation_decidee_le ON contestation (decidee_le DESC) WHERE statut <> 'OUVERTE';

-- Changer un réglage ne vise personne.
ALTER TABLE journal_admin ALTER COLUMN cible_id DROP NOT NULL;

-- Statistiques par jour
CREATE INDEX idx_visiteur_cree_le ON visiteur (cree_le);

-- Codes d'invitation. Seule une empreinte calculée avec la clé du serveur est gardée, jamais le code.
CREATE TABLE invitation (
    id               UUID         NOT NULL,
    empreinte        VARCHAR(64)  NOT NULL,
    note             VARCHAR(200) NOT NULL,
    utilisations_max INTEGER      NOT NULL,
    utilisations     INTEGER      NOT NULL DEFAULT 0,
    cree_le          TIMESTAMPTZ  NOT NULL,
    expire_le        TIMESTAMPTZ  NOT NULL,
    revoquee_le      TIMESTAMPTZ,
    CONSTRAINT pk_invitation PRIMARY KEY (id),
    CONSTRAINT uk_invitation_empreinte UNIQUE (empreinte),
    CONSTRAINT ck_invitation_utilisations CHECK (utilisations BETWEEN 0 AND utilisations_max),
    CONSTRAINT ck_invitation_duree CHECK (expire_le > cree_le)
);
CREATE INDEX idx_invitation_cree_le ON invitation (cree_le DESC);

-- Une seule ligne : le site est-il réservé aux personnes invitées ?
CREATE TABLE reglage_acces (
    id             SMALLINT NOT NULL DEFAULT 1,
    sur_invitation BOOLEAN  NOT NULL,
    CONSTRAINT pk_reglage_acces PRIMARY KEY (id),
    CONSTRAINT ck_reglage_acces_unique CHECK (id = 1)
);
INSERT INTO reglage_acces (sur_invitation) VALUES (FALSE);

GRANT SELECT, INSERT, UPDATE, DELETE ON invitation TO ${app_role};
GRANT SELECT, UPDATE ON reglage_acces TO ${app_role};
