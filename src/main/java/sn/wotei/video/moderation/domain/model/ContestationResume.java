package sn.wotei.video.moderation.domain.model;

import java.time.Instant;
import java.util.UUID;

public record ContestationResume(UUID id, Instant creeLe, int rang, Instant finSanction) {
}
