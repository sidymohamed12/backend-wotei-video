-- Un signalement fait à la main n'empêche plus de se recroiser (ADR 0020).
-- Restent bloquées les personnes séparées par l'analyse d'image. Les signalements eux-mêmes sont gardés.
DELETE FROM blocage b
WHERE NOT EXISTS (
    SELECT 1 FROM signalement s
    WHERE s.note_image IS NOT NULL
      AND ((s.auteur_id = b.visiteur_a AND s.cible_id = b.visiteur_b)
        OR (s.auteur_id = b.visiteur_b AND s.cible_id = b.visiteur_a)));
