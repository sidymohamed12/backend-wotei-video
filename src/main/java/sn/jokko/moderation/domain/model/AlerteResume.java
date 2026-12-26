package sn.jokko.moderation.domain.model;

import java.time.Instant;
import java.util.UUID;

public record AlerteResume(UUID id, Motif motif, Instant creeLe, boolean traitee) {
}
