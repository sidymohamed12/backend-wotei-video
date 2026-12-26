package sn.jokko.moderation.domain.model;

import java.util.List;

/**
 * @param note     raison de la décision, ou null tant que la contestation est ouverte
 * @param dossiers signalements qui ont provoqué la sanction ; vide si elle vient d'une alerte traitée
 */
public record ContestationDetail(ContestationResume resume, String texte, String note, List<Dossier> dossiers) {

    public ContestationDetail {
        dossiers = List.copyOf(dossiers);
    }
}
