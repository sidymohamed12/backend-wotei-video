package sn.jokko.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(name = "BannissementCree", description = "Bannissement enregistré")
public record BannissementCreeResponse(
        @Schema(description = "Identifiant", example = "9c0e7a44-3c55-4a43-8a0a-0f2a4b8a7e02") UUID id) {
}
