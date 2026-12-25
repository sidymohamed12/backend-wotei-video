package sn.wotei.video.rencontre.domain.port.in;

import java.util.UUID;
import sn.wotei.video.rencontre.domain.model.AccesIce;

public interface ObtenirAccesIceUseCase {

    AccesIce obtenir(UUID visiteurId, UUID rencontreId);
}
