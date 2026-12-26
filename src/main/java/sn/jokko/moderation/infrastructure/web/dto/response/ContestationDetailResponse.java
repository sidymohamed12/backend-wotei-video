package sn.jokko.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import sn.jokko.moderation.domain.model.ContestationDetail;

@Schema(name = "ContestationDetail", description = "Contestation et signalements qui ont mené à la suspension")
public record ContestationDetailResponse(
        @Schema(description = "Contestation") ContestationResponse contestation,
        @Schema(description = "Explication de la personne", example = "Je n'ai rien fait de mal.") String texte,
        @Schema(description = "Raison de la décision", example = "Signalements abusifs.", nullable = true) String note,
        @Schema(description = "Signalements en cause. Vide si la suspension vient d'une alerte traitée")
        List<DossierResponse> dossiers) {

    public static ContestationDetailResponse de(ContestationDetail detail) {
        return new ContestationDetailResponse(ContestationResponse.de(detail.resume()), detail.texte(), detail.note(),
                detail.dossiers().stream().map(DossierResponse::de).toList());
    }
}
