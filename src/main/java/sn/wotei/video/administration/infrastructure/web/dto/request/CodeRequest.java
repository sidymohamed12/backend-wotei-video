package sn.wotei.video.administration.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.util.UUID;

@Schema(name = "CodeConnexion", description = "Second temps de la connexion")
public record CodeRequest(
        @Schema(description = "Identifiant rendu par le premier temps",
                example = "7d3f0c52-6f0e-4a53-9a43-0d8f1c1b2a10") @NotNull UUID demandeId,
        @Schema(description = "Code à 6 chiffres reçu sur Telegram", example = "042817")
        @NotNull @Pattern(regexp = "\\d{6}") String code) {
}
