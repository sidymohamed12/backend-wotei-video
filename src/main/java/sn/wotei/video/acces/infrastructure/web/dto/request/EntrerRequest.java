package sn.wotei.video.acces.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@Schema(name = "Entrer", description = "Conditions acceptées à l'entrée du site")
public record EntrerRequest(
        @Schema(description = "Version des règles affichée à la personne", example = "2026-12")
        @NotBlank @Size(max = 20) String reglesVersion,

        @Schema(description = "La personne déclare avoir 18 ans ou plus", example = "true")
        @NotNull Boolean majeurDeclare,

        @Schema(description = "Pays choisi, code ISO à deux lettres", example = "SN")
        @NotNull @Pattern(regexp = "[A-Z]{2}") String pays,

        @Schema(description = "Jeton rendu par le widget Turnstile. Inutile pour un visiteur déjà connu",
                example = "0.abc", nullable = true)
        @Size(max = 2048) String jetonTurnstile,

        @Schema(description = "Code d'invitation, si le site est sur invitation", example = "DAKAR-2026",
                nullable = true)
        @Size(max = 100) String codeInvitation) {
}
