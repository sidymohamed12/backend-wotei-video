package sn.jokko.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import sn.jokko.moderation.domain.model.VerdictImage;

@Schema(name = "Verdict", description = "Ce que le site doit faire de la vidéo reçue")
public record VerdictResponse(
        @Schema(description = "SURE : montrer. DOUTEUSE : garder flou. NUDITE : garder flou, la rencontre se termine",
                example = "SURE") VerdictImage verdict) {
}
