package sn.wotei.video.moderation.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(name = "Contester", description = "Contestation d'une suspension")
public record ContesterRequest(
        @Schema(description = "Explication de la personne suspendue",
                example = "Je n'ai rien fait de mal, on m'a signalé pour rire.")
        @NotBlank @Size(max = 1000) String texte) {
}
