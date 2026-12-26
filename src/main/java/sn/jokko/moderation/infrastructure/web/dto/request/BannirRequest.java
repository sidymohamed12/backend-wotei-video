package sn.jokko.moderation.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(name = "Bannir", description = "Bannissement décidé à la main")
public record BannirRequest(
        @Schema(description = "Durée en heures, 90 jours au plus. Une adresse IP peut être partagée", example = "24")
        @NotNull @Min(1) @Max(2160) Integer heures,
        @Schema(description = "Raison, jamais montrée à la personne", example = "Insultes répétées.")
        @NotBlank @Size(max = 1000) String note) {
}
