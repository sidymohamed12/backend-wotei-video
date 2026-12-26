package sn.jokko.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;
import sn.jokko.moderation.domain.model.Bannissement;

@Schema(name = "Bannissement", description = "Un bannissement")
public record BannissementResponse(
        @Schema(description = "Identifiant", example = "9c0e7a44-3c55-4a43-8a0a-0f2a4b8a7e02") UUID id,
        @Schema(description = "1 pour un premier bannissement", example = "1") int rang,
        @Schema(description = "Début", example = "2026-12-25T20:00:00Z") Instant debut,
        @Schema(description = "Fin prévue. La personne voit cette date", example = "2026-12-26T20:00:00Z") Instant fin,
        @Schema(description = "Date de la levée", example = "2026-12-25T21:00:00Z", nullable = true) Instant leveeLe,
        @Schema(description = "Vrai si l'administrateur l'a décidé", example = "false") boolean parAdmin,
        @Schema(description = "Vrai si une contestation attend une réponse", example = "false") boolean contestee) {

    public static BannissementResponse de(Bannissement bannissement) {
        return new BannissementResponse(bannissement.id(), bannissement.rang(), bannissement.debut(),
                bannissement.fin(), bannissement.leveeLe(), bannissement.parAdmin(), bannissement.contestee());
    }
}
