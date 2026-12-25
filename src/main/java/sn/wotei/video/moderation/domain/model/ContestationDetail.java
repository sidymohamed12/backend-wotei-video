package sn.wotei.video.moderation.domain.model;

import java.util.List;

/** @param dossiers signalements qui ont provoqué la sanction ; vide si elle vient d'une alerte traitée */
public record ContestationDetail(ContestationResume resume, String texte, List<Dossier> dossiers) {

    public ContestationDetail {
        dossiers = List.copyOf(dossiers);
    }
}
