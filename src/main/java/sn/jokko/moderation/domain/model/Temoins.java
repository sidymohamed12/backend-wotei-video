package sn.jokko.moderation.domain.model;

/**
 * Personnes fiables différentes qui ont signalé un visiteur.
 *
 * @param signalements toutes, y compris celles dont le signalement vient d'une image
 * @param images       celles dont une image a été jugée de la nudité presque certaine
 */
public record Temoins(long signalements, long images) {
}
