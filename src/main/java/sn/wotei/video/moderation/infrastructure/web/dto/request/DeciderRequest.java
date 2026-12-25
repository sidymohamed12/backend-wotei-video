package sn.wotei.video.moderation.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import sn.wotei.video.moderation.domain.model.Decision;

@Schema(name = "DeciderContestation", description = "Réponse à une contestation")
public record DeciderRequest(
        @Schema(description = "ANNULEE lève la suspension tout de suite", example = "ANNULEE")
        @NotNull Decision decision,
        @Schema(description = "Raison de la décision, jamais montrée à la personne", example = "Signalements abusifs.")
        @NotBlank @Size(max = 1000) String note) {
}
