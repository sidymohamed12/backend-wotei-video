package sn.wotei.video.moderation.domain.service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import sn.wotei.video.moderation.domain.model.HistoriqueRapporteur;
import sn.wotei.video.moderation.domain.model.Sanction;

/** Qui compte comme rapporteur fiable, et quelle sanction en découle (ADR 0007). */
public class PolitiqueSanction {

    public static final Duration CONVERSATION_LONGUE = Duration.ofSeconds(30);

    private static final Duration ANCIENNETE_MIN = Duration.ofHours(24);
    private static final int CONVERSATIONS_MIN = 3;
    private static final int SIGNALEMENTS_SUSPECTS = 6;

    private final ReglesModeration regles;

    public PolitiqueSanction(ReglesModeration regles) {
        this.regles = regles;
    }

    public ReglesModeration regles() {
        return regles;
    }

    public boolean estFiable(HistoriqueRapporteur auteur) {
        boolean connu = auteur.anciennete().compareTo(ANCIENNETE_MIN) >= 0
                && auteur.activite().rencontresLongues() >= CONVERSATIONS_MIN;
        return connu && !auteur.suspendu() && !signaleTropSouvent(auteur);
    }

    public boolean doitSanctionner(long rapporteursFiables) {
        return rapporteursFiables >= regles.seuilRapporteurs();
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
