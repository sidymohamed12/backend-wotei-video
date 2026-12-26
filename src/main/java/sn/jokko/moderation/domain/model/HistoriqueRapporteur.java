package sn.jokko.moderation.domain.model;

import java.time.Duration;
import sn.jokko.shared.domain.model.ActiviteVisiteur;

/** @param signalementsRecents signalement en cours compris */
public record HistoriqueRapporteur(
        Duration anciennete, ActiviteVisiteur activite, long signalementsRecents, boolean suspendu) {
}
