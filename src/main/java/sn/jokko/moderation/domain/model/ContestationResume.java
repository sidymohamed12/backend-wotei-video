package sn.jokko.moderation.domain.model;

import java.time.Instant;
import java.util.UUID;

/** @param decision null tant que la contestation est ouverte */
public record ContestationResume(UUID id, Instant creeLe, int rang, Instant finSanction, Decision decision) {
}
