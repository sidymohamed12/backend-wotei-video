package sn.jokko.rencontre.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Rencontre sans fin enregistrée. */
public record RencontreOuverte(UUID id, Instant demarreeLe, List<UUID> participants) {

    public RencontreOuverte {
        participants = List.copyOf(participants);
    }
}
