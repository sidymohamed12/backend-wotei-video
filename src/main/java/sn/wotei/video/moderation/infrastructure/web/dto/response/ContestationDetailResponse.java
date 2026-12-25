package sn.wotei.video.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import sn.wotei.video.moderation.domain.model.ContestationDetail;

@Schema(name = "ContestationDetail", description = "Contestation et signalements qui ont mené à la suspension")
public record ContestationDetailResponse(
        @Schema(description = "Contestation") ContestationResponse contestation,
        @Schema(description = "Explication de la personne", example = "Je n'ai rien fait de mal.") String texte,
        @Schema(description = "Signalements fiables. Vide si la suspension vient d'une alerte traitée")
        List<DossierResponse> dossiers) {

    public static ContestationDetailResponse de(ContestationDetail detail) {
        return new ContestationDetailResponse(ContestationResponse.de(detail.resume()), detail.texte(),
                detail.dossiers().stream().map(DossierResponse::de).toList());
    }
}
