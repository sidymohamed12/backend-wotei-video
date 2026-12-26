package sn.jokko.moderation.domain.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import sn.jokko.moderation.domain.command.LeverCommand;
import sn.jokko.moderation.domain.model.Bannissement;
import sn.jokko.moderation.domain.model.BannissementDetail;
import sn.jokko.shared.domain.model.Tranche;

/** Bannissements vus et décidés par l'administrateur. */
public interface BannissementRepository {

    Tranche<Bannissement> lister(boolean enCours, int page, Instant date);

    Optional<BannissementDetail> trouver(UUID id);

    /** Marque un bannissement comme décidé par l'administrateur, avec sa raison. */
    void motiver(UUID id, String note);

    /** Rend faux si ce bannissement est déjà terminé ou levé. */
    boolean lever(LeverCommand command, Instant date);
}
