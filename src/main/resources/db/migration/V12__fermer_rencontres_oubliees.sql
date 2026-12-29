-- Rencontres restées ouvertes après un arrêt du serveur. Leur vraie durée est inconnue : elles comptent pour zéro
-- au lieu de plusieurs jours. Les plus récentes sont laissées à la tâche planifiée, car un appel peut être en cours.
UPDATE participant_rencontre p SET quitte_le = r.demarree_le
FROM rencontre r
WHERE r.id = p.rencontre_id AND p.quitte_le IS NULL
  AND r.terminee_le IS NULL AND r.demarree_le < now() - interval '1 day';

UPDATE rencontre SET terminee_le = demarree_le, raison_fin = 'ERREUR_SERVEUR'
WHERE terminee_le IS NULL AND demarree_le < now() - interval '1 day';

-- La tâche les cherche chaque minute.
CREATE INDEX idx_rencontre_ouverte ON rencontre (demarree_le) WHERE terminee_le IS NULL;
