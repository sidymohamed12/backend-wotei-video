package sn.wotei.video.rencontre.domain.port.in;

import java.util.UUID;

public interface RejoindreFileUseCase {

    void rejoindre(UUID visiteurId, String pays);
}
