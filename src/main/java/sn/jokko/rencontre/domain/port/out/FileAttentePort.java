package sn.jokko.rencontre.domain.port.out;

import java.util.Optional;
import java.util.UUID;
import sn.jokko.rencontre.domain.model.Participation;

/** État en direct des visiteurs. Chaque opération est atomique. */
public interface FileAttentePort {

    /**
     * Apparie de préférence avec quelqu'un qu'on n'a pas quitté récemment, sinon met en attente.
     * Vide si personne ou déjà en rencontre.
     */
    Optional<Participation> apparier(UUID visiteurId, String pays, UUID rencontreId);

    void quitter(UUID visiteurId);

    Optional<Participation> participationEnCours(UUID visiteurId);

    /** Prolonge l'état du visiteur et rend le pays où il attend, s'il attend. */
    Optional<String> prolonger(UUID visiteurId);

    void liberer(Participation participation, boolean eviterDeSeRetrouver);
}
