package sn.jokko.moderation.domain.model;

import java.util.List;

/**
 * @param note      raison écrite par l'administrateur, ou null
 * @param noteLevee raison de la levée, ou null
 * @param dossiers  signalements reçus dans la période qui a précédé le bannissement
 */
public record BannissementDetail(Bannissement bannissement, String note, String noteLevee, List<Dossier> dossiers) {

    public BannissementDetail {
        dossiers = List.copyOf(dossiers);
    }
}
