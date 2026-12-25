package sn.wotei.video.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;
import sn.wotei.video.moderation.domain.model.SanctionEnCours;

@Schema(name = "Suspension", description = "Suspension en cours")
public record SanctionResponse(
        @Schema(description = "Identifiant, à utiliser pour contester",
                example = "5a3f8a56-1d1c-4b5e-8f0e-2a6d6a1f9c33") UUID id,
        @Schema(description = "Début", example = "2026-12-25T20:00:00Z") Instant debut,
        @Schema(description = "Fin", example = "2026-12-26T20:00:00Z") Instant fin,
        @Schema(description = "Vrai si une contestation est encore possible", example = "true") boolean contestable) {

    public static SanctionResponse de(SanctionEnCours enCours) {
        return new SanctionResponse(enCours.sanction().id(), enCours.sanction().debut(), enCours.sanction().fin(),
                !enCours.contestee());
    }
}
