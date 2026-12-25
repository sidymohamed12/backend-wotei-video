package sn.wotei.video.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import sn.wotei.video.moderation.domain.model.AlerteDetail;

@Schema(name = "AlerteDetail", description = "Alerte grave et sa preuve")
public record AlerteDetailResponse(
        @Schema(description = "Signalement") DossierResponse dossier,
        @Schema(description = "Nombre de signalements reçus par cette personne", example = "2") long signalementsRecus,
        @Schema(description = "Vrai si elle est suspendue en ce moment", example = "false") boolean cibleSuspendue,
        @Schema(description = "Vrai si l'alerte est traitée", example = "false") boolean traitee,
        @Schema(description = "Note du traitement", example = "Signalé à la police le 26/12.", nullable = true)
        String note) {

    public static AlerteDetailResponse de(AlerteDetail alerte) {
        return new AlerteDetailResponse(DossierResponse.de(alerte.dossier()), alerte.signalementsRecus(),
                alerte.cibleSuspendue(), alerte.traitee(), alerte.note());
    }
}
