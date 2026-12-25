package sn.wotei.video.rencontre.domain.port.in;

import java.util.UUID;
import sn.wotei.video.rencontre.domain.model.MessageRelaye;

public interface ConverserUseCase {

    /** Filtre le message et en garde une copie de courte durée, utile seulement en cas de signalement. */
    MessageRelaye envoyer(UUID visiteurId, UUID rencontreId, String texte);
}
