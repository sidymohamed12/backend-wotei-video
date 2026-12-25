package sn.wotei.video.rencontre.domain.port.out;

import java.util.Optional;
import java.util.UUID;
import sn.wotei.video.rencontre.domain.model.Participation;

/** État en direct des visiteurs. Chaque opération est atomique. */
public interface FileAttentePort {

    /** Apparie avec le plus ancien candidat possible, sinon met en attente. Vide si personne ou déjà en rencontre. */
    Optional<Participation> apparier(UUID visiteurId, String pays, UUID rencontreId);

    void quitter(UUID visiteurId);

    Optional<Participation> participationEnCours(UUID visiteurId);

    /** Prolonge l'état du visiteur et rend le pays où il attend, s'il attend. */
    Optional<String> prolonger(UUID visiteurId);

    void liberer(Participation participation, boolean eviterDeSeRetrouver);
}
