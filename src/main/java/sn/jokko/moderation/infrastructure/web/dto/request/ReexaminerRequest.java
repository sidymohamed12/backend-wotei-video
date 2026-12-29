package sn.jokko.moderation.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(name = "ReexaminerPreuve", description = "Décision sur une preuve gelée")
public record ReexaminerRequest(
        @Schema(description = "Raison de la décision", example = "Enquête toujours en cours.")
        @NotBlank @Size(max = 1000) String note,
        @Schema(description = "Vrai pour la garder encore, faux pour lever le gel", example = "false")
        @NotNull Boolean conserver) {
}
