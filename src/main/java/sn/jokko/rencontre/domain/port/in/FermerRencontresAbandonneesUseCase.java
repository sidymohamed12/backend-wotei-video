package sn.jokko.rencontre.domain.port.in;

public interface FermerRencontresAbandonneesUseCase {

    /** Ferme en base les rencontres que plus personne ne tient. Rend leur nombre. Rejouable. */
    int fermer();
}
