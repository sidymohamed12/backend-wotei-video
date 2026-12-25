package sn.wotei.video.moderation.infrastructure.web.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;
import sn.wotei.video.moderation.domain.model.Motif;

@Schema(name = "Signaler", description = "Signalement de l'autre personne d'une rencontre")
public record SignalerRequest(
        @Schema(description = "Rencontre en cours, ou terminée depuis moins de 10 minutes",
                example = "7d3f0c52-6f0e-4a53-9a43-0d8f1c1b2a10")
        @NotNull UUID rencontreId,

        @Schema(description = "Raison du signalement", example = "HARCELEMENT")
        @NotNull Motif motif) {
}
