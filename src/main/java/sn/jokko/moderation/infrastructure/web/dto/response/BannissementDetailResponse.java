package sn.jokko.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import sn.jokko.moderation.domain.model.BannissementDetail;

@Schema(name = "BannissementDetail", description = "Un bannissement et les signalements qui l'ont précédé")
public record BannissementDetailResponse(
        @Schema(description = "Bannissement") BannissementResponse bannissement,
        @Schema(description = "Raison écrite par l'administrateur", example = "Insultes répétées.", nullable = true)
        String note,
        @Schema(description = "Raison de la levée", example = "Erreur de la détection.", nullable = true)
        String noteLevee,
        @Schema(description = "Signalements, du plus ancien au plus récent") List<DossierResponse> dossiers) {

    public static BannissementDetailResponse de(BannissementDetail detail) {
        return new BannissementDetailResponse(BannissementResponse.de(detail.bannissement()), detail.note(),
                detail.noteLevee(), detail.dossiers().stream().map(DossierResponse::de).toList());
    }
}
