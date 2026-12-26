package sn.jokko.shared.domain.event;

import java.util.UUID;

/** Un nouveau signalement a visé ce visiteur, sans le faire suspendre. */
public record PersonneSignalee(UUID visiteurId) {
}
