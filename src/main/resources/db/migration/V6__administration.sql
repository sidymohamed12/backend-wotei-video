-- Dernière visite, pour oublier les visiteurs inactifs.
ALTER TABLE visiteur ADD COLUMN vu_le TIMESTAMPTZ NOT NULL DEFAULT now();
CREATE INDEX idx_visiteur_vu_le ON visiteur (vu_le);

CREATE INDEX idx_rencontre_demarree_le ON rencontre (demarree_le);

-- Suivi des alertes graves (signalements gelés)
ALTER TABLE signalement
    ADD COLUMN notifie_le TIMESTAMPTZ,
    ADD COLUMN traite_le  TIMESTAMPTZ,
    ADD COLUMN note       VARCHAR(1000);
CREATE INDEX idx_signalement_a_notifier ON signalement (cree_le) WHERE gel AND notifie_le IS NULL;
CREATE INDEX idx_signalement_a_traiter ON signalement (cree_le DESC) WHERE gel AND traite_le IS NULL;

ALTER TABLE contestation
    ADD COLUMN notifiee_le TIMESTAMPTZ,
    ADD COLUMN decidee_le  TIMESTAMPTZ,
    ADD COLUMN note        VARCHAR(1000);
CREATE INDEX idx_contestation_a_notifier ON contestation (cree_le) WHERE notifiee_le IS NULL;

-- Qui a lu ou décidé quoi. Ajouts seulement : l'application ne peut pas modifier une ligne.
CREATE TABLE journal_admin (
    id       BIGINT GENERATED ALWAYS AS IDENTITY,
    action   VARCHAR(40) NOT NULL,
    cible_id UUID        NOT NULL,
    fait_le  TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_journal_admin PRIMARY KEY (id)
);
CREATE INDEX idx_journal_admin_cible ON journal_admin (cible_id);
CREATE INDEX idx_journal_admin_fait_le ON journal_admin (fait_le);

GRANT SELECT, INSERT, DELETE ON journal_admin TO ${app_role};
