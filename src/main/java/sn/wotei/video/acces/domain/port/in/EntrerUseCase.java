package sn.wotei.video.acces.domain.port.in;

import sn.wotei.video.acces.domain.command.EntrerCommand;
import sn.wotei.video.acces.domain.model.Visiteur;

public interface EntrerUseCase {

    /** Crée le visiteur, ou met à jour son acceptation des règles s'il est déjà connu. */
    Visiteur entrer(EntrerCommand command);
}
