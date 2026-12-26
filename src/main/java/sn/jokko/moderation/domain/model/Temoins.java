package sn.jokko.moderation.domain.model;

/**
 * Machines différentes d'où un visiteur a été signalé.
 *
 * @param signalements toutes, y compris celles dont le signalement vient d'une image
 * @param images       celles d'une personne fiable dont une image a été jugée de la nudité presque certaine
 */
public record Temoins(long signalements, long images) {
}
