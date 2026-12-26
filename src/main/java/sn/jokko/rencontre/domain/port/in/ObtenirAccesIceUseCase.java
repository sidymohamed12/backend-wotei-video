package sn.jokko.rencontre.domain.port.in;

import java.util.UUID;
import sn.jokko.rencontre.domain.model.AccesIce;

public interface ObtenirAccesIceUseCase {

    AccesIce obtenir(UUID visiteurId, UUID rencontreId);
}
