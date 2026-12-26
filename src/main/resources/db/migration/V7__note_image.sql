-- Note de nudité quand le signalement vient de l'analyse d'une image. L'image n'est jamais gardée.
ALTER TABLE signalement ADD COLUMN note_image DOUBLE PRECISION;
ALTER TABLE signalement ADD CONSTRAINT ck_signalement_note_image CHECK (note_image BETWEEN 0 AND 1);
