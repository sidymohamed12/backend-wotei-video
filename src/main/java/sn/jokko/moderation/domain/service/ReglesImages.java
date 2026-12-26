package sn.jokko.moderation.domain.service;

/**
 * Réglages de la détection de nudité (ADR 0007). Les notes vont de 0 à 1.
 *
 * @param seuilFlou        à partir de cette note, l'image reste floue
 * @param seuilNudite      à partir de cette note, la rencontre se termine et la personne est signalée
 * @param temoinsMinimum   personnes fiables différentes à qui c'est arrivé avant une sanction
 */
public record ReglesImages(double seuilFlou, double seuilNudite, int temoinsMinimum) {

    public ReglesImages {
        if (seuilFlou <= 0 || seuilNudite < seuilFlou || seuilNudite > 1 || temoinsMinimum < 1) {
            throw new IllegalArgumentException("Seuils de nudité incohérents");
        }
    }
}
