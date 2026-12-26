-- Signalements et bannissements suivent l'adresse IP (ADR 0016).
-- Seule une empreinte calculée avec la clé du serveur est gardée, jamais l'adresse.
ALTER TABLE visiteur ADD COLUMN ip_empreinte VARCHAR(64);
COMMENT ON COLUMN visiteur.ip_empreinte IS 'Empreinte de l''adresse IP de la dernière connexion';

ALTER TABLE signalement
    ADD COLUMN auteur_ip VARCHAR(64),
    ADD COLUMN cible_ip  VARCHAR(64);
CREATE INDEX idx_signalement_cible_ip ON signalement (cible_ip, cree_le DESC) WHERE cible_ip IS NOT NULL;

ALTER TABLE sanction ADD COLUMN ip VARCHAR(64);
CREATE INDEX idx_sanction_ip ON sanction (ip, debut DESC) WHERE ip IS NOT NULL;

-- Tous les signalements sont envoyés à l'administrateur, plus seulement les motifs graves.
-- Les anciens sont marqués comme déjà annoncés, pour ne pas les envoyer d'un coup.
UPDATE signalement SET notifie_le = now() WHERE notifie_le IS NULL AND NOT gel;
DROP INDEX idx_signalement_a_notifier;
CREATE INDEX idx_signalement_a_notifier ON signalement (cree_le) WHERE notifie_le IS NULL;
