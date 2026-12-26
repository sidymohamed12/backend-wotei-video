-- Plus rien n'empêche deux personnes de se recroiser (ADR 0020). Les signalements sont gardés.
-- La table reste, vide : la version précédente de l'API la lit encore pendant la mise en ligne ou un retour arrière.
DELETE FROM blocage;
