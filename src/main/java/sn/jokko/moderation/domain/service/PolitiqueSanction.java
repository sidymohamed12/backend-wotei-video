package sn.jokko.moderation.domain.service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import sn.jokko.moderation.domain.model.HistoriqueRapporteur;
import sn.jokko.moderation.domain.model.Sanction;
import sn.jokko.moderation.domain.model.Temoins;
import sn.jokko.moderation.domain.model.VerdictImage;

/** Qui compte comme rapporteur fiable, et quelle sanction en découle (ADR 0007). */
public class PolitiqueSanction {

    public static final Duration CONVERSATION_LONGUE = Duration.ofSeconds(30);

    private static final Duration ANCIENNETE_MIN = Duration.ofHours(24);
    private static final int CONVERSATIONS_MIN = 3;
    private static final int SIGNALEMENTS_SUSPECTS = 6;

    private final ReglesModeration regles;
    private final ReglesImages images;

    public PolitiqueSanction(ReglesModeration regles, ReglesImages images) {
        this.regles = regles;
        this.images = images;
    }

    public ReglesModeration regles() {
        return regles;
    }

    public boolean estFiable(HistoriqueRapporteur auteur) {
        boolean connu = auteur.anciennete().compareTo(ANCIENNETE_MIN) >= 0
                && auteur.activite().rencontresLongues() >= CONVERSATIONS_MIN;
        return connu && !auteur.suspendu() && !signaleTropSouvent(auteur);
    }

    /**
     * Jamais sur une seule image : elle vient du navigateur de l'autre personne, qui peut en fabriquer une fausse,
     * et la détection peut se tromper.
     */
    public boolean doitSanctionner(Temoins temoins) {
        return temoins.signalements() >= regles.seuilRapporteurs() || temoins.images() >= images.temoinsMinimum();
    }

    public VerdictImage juger(double note) {
        if (note >= images.seuilNudite()) {
            return VerdictImage.NUDITE;
        }
        return note >= images.seuilFlou() ? VerdictImage.DOUTEUSE : VerdictImage.SURE;
    }

    public Sanction sanctionner(UUID visiteurId, long sanctionsPassees, Instant debut) {
        int rang = (int) Math.min(sanctionsPassees + 1, regles.durees().size());
        return new Sanction(UUID.randomUUID(), visiteurId, rang, debut, debut.plus(regles.durees().get(rang - 1)));
    }

    /** Signaler plus d'une rencontre sur deux ressemble à un abus. */
    private static boolean signaleTropSouvent(HistoriqueRapporteur auteur) {
        long signalements = auteur.signalementsRecents();
        return signalements >= SIGNALEMENTS_SUSPECTS
                && signalements * 2 > auteur.activite().rencontresRecentes();
    }
}
