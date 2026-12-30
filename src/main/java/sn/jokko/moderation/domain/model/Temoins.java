package sn.jokko.moderation.domain.model;

/**
 * Machines différentes d'où un visiteur a été signalé.
 *
 * @param signalements toutes, y compris celles dont une image a déclenché ou confirmé le signalement
 * @param images       celles d'une personne fiable dont une image a été jugée de la nudité presque certaine
 */
public record Temoins(long signalements, long images) {
}
