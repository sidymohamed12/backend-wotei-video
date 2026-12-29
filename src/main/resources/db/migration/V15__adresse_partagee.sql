-- Compter les visiteurs d'une même adresse, pour ne pas bannir tout un réseau partagé (ADR 0025).
CREATE INDEX idx_visiteur_ip_empreinte ON visiteur (ip_empreinte) WHERE ip_empreinte IS NOT NULL;
