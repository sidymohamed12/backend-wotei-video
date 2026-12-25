package sn.wotei.video.shared.domain.event;

import java.time.Instant;
import java.util.UUID;

public record SanctionPrononcee(UUID visiteurId, Instant fin) {
}
