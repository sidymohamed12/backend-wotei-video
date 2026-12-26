package sn.jokko.acces.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.UUID;

@Schema(name = "InvitationCreee", description = "Code à transmettre")
public record InvitationCreeeResponse(
        @Schema(description = "Identifiant", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01") UUID id,
        @Schema(description = "Le code. Il ne pourra plus être relu", example = "JOKKO-7KQ2MPX9RT") String code) {
}
