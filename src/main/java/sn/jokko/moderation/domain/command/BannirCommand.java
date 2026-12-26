package sn.jokko.moderation.domain.command;

import java.time.Duration;
import java.util.UUID;

/** @param signalementId signalement qui désigne la personne à bannir */
public record BannirCommand(UUID signalementId, Duration duree, String note) {
}
