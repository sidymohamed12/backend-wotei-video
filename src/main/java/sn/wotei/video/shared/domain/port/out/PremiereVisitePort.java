package sn.wotei.video.shared.domain.port.out;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

public interface PremiereVisitePort {

    Optional<Instant> premiereVisite(UUID visiteurId);
}
