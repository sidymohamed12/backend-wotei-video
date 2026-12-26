package sn.jokko.acces.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(name = "CreerInvitation", description = "Nouveau code d'invitation")
public record CreerInvitationRequest(
        @Schema(description = "Pour s'y retrouver", example = "Amis de Dakar") @NotBlank @Size(max = 200) String note,
        @Schema(description = "Nombre de personnes qui peuvent l'utiliser", example = "20")
        @NotNull @Min(1) @Max(10000) Integer utilisationsMax,
        @Schema(description = "Durée de validité en jours", example = "30")
        @NotNull @Min(1) @Max(365) Integer jours) {
}
