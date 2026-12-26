package sn.jokko.moderation.domain.command;

import java.util.UUID;
import sn.jokko.moderation.domain.model.Decision;

public record DeciderCommand(UUID contestationId, Decision decision, String note) {
}
