package sn.wotei.video.moderation.domain.model;

/** @param contestee une sanction ne se conteste qu'une fois */
public record SanctionEnCours(Sanction sanction, boolean contestee) {
}
