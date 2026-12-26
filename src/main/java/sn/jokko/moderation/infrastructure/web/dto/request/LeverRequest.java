package sn.jokko.moderation.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "LeverBannissement", description = "Fin anticipée d'un bannissement")
public record LeverRequest(
        @Schema(description = "Raison, jamais montrée à la personne", example = "Erreur de la détection.")
        @NotBlank @Size(max = 1000) String note) {
}
