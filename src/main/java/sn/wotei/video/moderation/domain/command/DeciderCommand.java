package sn.wotei.video.moderation.domain.command;

import java.util.UUID;
import sn.wotei.video.moderation.domain.model.Decision;

public record DeciderCommand(UUID contestationId, Decision decision, String note) {
}
