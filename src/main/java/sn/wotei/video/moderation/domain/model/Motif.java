package sn.wotei.video.moderation.domain.model;

/** Pourquoi une personne est signalée. */
public enum Motif {
    NUDITE, MINEUR, HARCELEMENT, HAINE, SPAM, CHANTAGE, AUTRE;

    /** Les preuves d'un motif grave ne sont jamais supprimées automatiquement. */
    public boolean grave() {
        return this == MINEUR || this == CHANTAGE;
    }
}
