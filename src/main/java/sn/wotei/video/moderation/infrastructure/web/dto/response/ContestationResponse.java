package sn.wotei.video.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;
import sn.wotei.video.moderation.domain.model.ContestationResume;

@Schema(name = "Contestation", description = "Contestation à examiner")
public record ContestationResponse(
        @Schema(description = "Identifiant", example = "9c0e7a44-3c55-4a43-8a0a-0f2a4b8a7e02") UUID id,
        @Schema(description = "Date", example = "2026-12-25T21:00:00Z") Instant creeLe,
        @Schema(description = "1 pour une première suspension", example = "1") int rang,
        @Schema(description = "Fin de la suspension", example = "2026-12-26T20:00:00Z") Instant finSanction) {

    public static ContestationResponse de(ContestationResume contestation) {
        return new ContestationResponse(
                contestation.id(), contestation.creeLe(), contestation.rang(), contestation.finSanction());
    }
}
