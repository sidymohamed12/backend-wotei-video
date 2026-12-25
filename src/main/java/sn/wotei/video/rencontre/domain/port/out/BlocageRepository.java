package sn.wotei.video.rencontre.domain.port.out;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface BlocageRepository {

    void bloquer(UUID visiteurA, UUID visiteurB, Instant date);

    /** Tous ceux que ce visiteur ne doit plus rencontrer, qui que ce soit qui ait signalé l'autre. */
    List<UUID> bloquesAvec(UUID visiteurId);
}
