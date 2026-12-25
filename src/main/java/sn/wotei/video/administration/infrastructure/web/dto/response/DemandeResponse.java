package sn.wotei.video.administration.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(name = "DemandeConnexion", description = "Le code est parti sur Telegram")
public record DemandeResponse(
        @Schema(description = "À renvoyer avec le code", example = "7d3f0c52-6f0e-4a53-9a43-0d8f1c1b2a10")
        UUID demandeId) {
}
