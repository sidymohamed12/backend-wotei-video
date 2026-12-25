package sn.wotei.video.moderation.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(name = "TraiterAlerte", description = "Décision sur une alerte grave")
public record TraiterAlerteRequest(
        @Schema(description = "Ce qui a été constaté et fait", example = "Signalé à la police le 26/12.")
        @NotBlank @Size(max = 1000) String note,
        @Schema(description = "Suspendre la personne pour la durée la plus longue", example = "true")
        @NotNull Boolean suspendre,
        @Schema(description = "Garder les preuves sans limite de temps, par exemple pour la police", example = "true")
        @NotNull Boolean conserver) {
}
