package sn.wotei.video.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.UUID;
import sn.wotei.video.moderation.domain.model.AlerteResume;
import sn.wotei.video.moderation.domain.model.Motif;

@Schema(name = "Alerte", description = "Alerte grave, sans le contenu du chat")
public record AlerteResponse(
        @Schema(description = "Identifiant", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01") UUID id,
        @Schema(description = "Motif", example = "CHANTAGE") Motif motif,
        @Schema(description = "Date du signalement", example = "2026-12-25T20:00:00Z") Instant creeLe,
        @Schema(description = "Vrai si l'alerte est traitée", example = "false") boolean traitee) {

    public static AlerteResponse de(AlerteResume alerte) {
        return new AlerteResponse(alerte.id(), alerte.motif(), alerte.creeLe(), alerte.traitee());
    }
}
