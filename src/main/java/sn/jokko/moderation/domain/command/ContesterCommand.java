package sn.jokko.moderation.domain.command;

import java.util.UUID;

public record ContesterCommand(UUID visiteurId, UUID sanctionId, String texte) {
}
