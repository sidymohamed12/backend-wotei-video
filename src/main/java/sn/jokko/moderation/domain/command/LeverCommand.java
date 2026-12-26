package sn.jokko.moderation.domain.command;

import java.util.UUID;

public record LeverCommand(UUID bannissementId, String note) {
}
