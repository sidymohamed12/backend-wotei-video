-- Une preuve gelée doit être réexaminée au bout de 2 ans au plus (ADR 0008).
ALTER TABLE signalement
    ADD COLUMN reexaminee_le  TIMESTAMPTZ,
    ADD COLUMN note_reexamen  VARCHAR(1000);
COMMENT ON COLUMN signalement.reexaminee_le IS 'Dernière décision de garder ou de libérer la preuve gelée';
CREATE INDEX idx_signalement_gele ON signalement (cree_le) WHERE gel;
