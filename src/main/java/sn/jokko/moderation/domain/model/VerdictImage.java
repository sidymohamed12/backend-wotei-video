package sn.jokko.moderation.domain.model;

/** Conséquence de la note d'une image. */
public enum VerdictImage {
    /** L'image peut être montrée. */
    SURE,
    /** À garder floue, sans conséquence pour la personne filmée. */
    DOUTEUSE,
    /** Nudité presque certaine : la rencontre se termine. */
    NUDITE
}
