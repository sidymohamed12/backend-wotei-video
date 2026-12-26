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
     * Tout le monde compte, une fois par machine. Deux images de nudité vues par des personnes fiables suffisent aussi,
     * mais jamais une seule : elle vient du navigateur de l'autre personne, qui peut en fabriquer une fausse,
     * et la détection peut se tromper.
     */
    public boolean doitSanctionner(Temoins temoins) {
        return temoins.signalements() >= regles.seuilSignalements() || temoins.images() >= images.temoinsMinimum();
    }

    public VerdictImage juger(double note) {
        if (note >= images.seuilNudite()) {
            return VerdictImage.NUDITE;
        }
        return note >= images.seuilFlou() ? VerdictImage.DOUTEUSE : VerdictImage.SURE;
    }

    public Sanction bannir(UUID visiteurId, long sanctionsPassees, Instant debut) {
        return sanctionner(visiteurId, sanctionsPassees, debut, regles.dureeBannissement());
    }

    /** Décidée par l'administrateur, pour la durée qu'il choisit. */
    public Sanction suspendre(UUID visiteurId, long sanctionsPassees, Instant debut, Duration duree) {
        return sanctionner(visiteurId, sanctionsPassees, debut, duree);
    }

    private static Sanction sanctionner(UUID visiteurId, long sanctionsPassees, Instant debut, Duration duree) {
        int rang = Math.toIntExact(sanctionsPassees + 1);
        return new Sanction(UUID.randomUUID(), visiteurId, rang, debut, debut.plus(duree));
    }

    /** Signaler plus d'une rencontre sur deux ressemble à un abus. */
    private static boolean signaleTropSouvent(HistoriqueRapporteur auteur) {
        long signalements = auteur.signalementsRecents();
        return signalements >= SIGNALEMENTS_SUSPECTS
                && signalements * 2 > auteur.activite().rencontresRecentes();
    }
}
