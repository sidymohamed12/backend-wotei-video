package sn.wotei.video.shared.domain.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface SuspensionPort {

    /** Fin de la suspension en cours, s'il y en a une. */
    Optional<Instant> suspenduJusqua(UUID visiteurId);
}
