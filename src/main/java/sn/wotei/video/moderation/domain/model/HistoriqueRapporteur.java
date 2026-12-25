package sn.wotei.video.moderation.domain.model;

import java.time.Duration;
import sn.wotei.video.shared.domain.model.ActiviteVisiteur;

/** @param signalementsRecents signalement en cours compris */
public record HistoriqueRapporteur(
        Duration anciennete, ActiviteVisiteur activite, long signalementsRecents, boolean suspendu) {
}
