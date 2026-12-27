package sn.jokko.rencontre.domain.port.out;

import java.util.Optional;
import java.util.UUID;
import sn.jokko.rencontre.domain.model.Participation;
import sn.jokko.rencontre.domain.model.Recherche;

/** État en direct des visiteurs. Chaque opération est atomique. */
public interface FileAttentePort {

    /**
     * Apparie avec quelqu'un qui veut le même type d'appel, de préférence quelqu'un qu'on n'a pas quitté récemment, sinon met en attente.
     * Vide si personne ou déjà en rencontre.
     */
    Optional<Participation> apparier(UUID visiteurId, Recherche recherche, UUID rencontreId);

    void quitter(UUID visiteurId);

    Optional<Participation> participationEnCours(UUID visiteurId);

    /** Prolonge l'état du visiteur et rend ce qu'il cherche, s'il attend. */
    Optional<Recherche> prolonger(UUID visiteurId);

    void liberer(Participation participation, boolean eviterDeSeRetrouver);
}
