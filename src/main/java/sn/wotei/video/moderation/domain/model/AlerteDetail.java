package sn.wotei.video.moderation.domain.model;

/**
 * @param signalementsRecus nombre total de signalements contre cette personne
 * @param cibleSuspendue    vrai si elle est suspendue en ce moment
 * @param note              null tant que l'alerte n'est pas traitée
 */
public record AlerteDetail(
        Dossier dossier, long signalementsRecus, boolean cibleSuspendue, boolean traitee, String note) {
}
