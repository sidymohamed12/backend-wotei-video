package sn.wotei.video.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(name = "SignalementRecu", description = "Accusé de réception")
public record SignalementResponse(
        @Schema(description = "Identifiant du signalement", example = "0b7c7a52-54e5-4d0c-8a59-4e4b7bb7a001")
        UUID signalementId) {
}
