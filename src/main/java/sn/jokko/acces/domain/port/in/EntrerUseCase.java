package sn.jokko.acces.domain.port.in;

import sn.jokko.acces.domain.command.EntrerCommand;
import sn.jokko.acces.domain.model.Visiteur;

public interface EntrerUseCase {

    /** Crée le visiteur, ou met à jour son acceptation des règles s'il est déjà connu. */
    Visiteur entrer(EntrerCommand command);
}
