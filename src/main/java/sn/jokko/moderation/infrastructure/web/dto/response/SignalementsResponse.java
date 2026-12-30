package sn.jokko.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.model.SignalementResume;
import sn.jokko.shared.domain.model.Tranche;

@Schema(name = "Signalements", description = "Une page de signalements")
public record SignalementsResponse(
        @Schema(description = "Signalements, sans le contenu du chat") List<ElementResponse> elements,
        @Schema(description = "Numéro de page, à partir de 0", example = "0") int page,
        @Schema(description = "Éléments par page", example = "50") int taille,
        @Schema(description = "Éléments au total", example = "120") long total) {

    public static SignalementsResponse de(Tranche<SignalementResume> tranche) {
        return new SignalementsResponse(tranche.elements().stream().map(ElementResponse::de).toList(),
                tranche.numero(), Tranche.TAILLE, tranche.total());
    }

    @Schema(name = "SignalementResume", description = "Un signalement de la liste")
    public record ElementResponse(
            @Schema(description = "Identifiant", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01") UUID id,
            @Schema(description = "Motif", example = "HARCELEMENT") Motif motif,
            @Schema(description = "Vrai si une image a déclenché ou confirmé le signalement", example = "false") boolean automatique,
            @Schema(description = "Date", example = "2026-12-25T20:00:00Z") Instant creeLe,
            @Schema(description = "Signalements contre cette personne ou son adresse IP", example = "2") long recus,
            @Schema(description = "Vrai si elle est bannie en ce moment", example = "false") boolean cibleBannie) {

        static ElementResponse de(SignalementResume resume) {
            return new ElementResponse(resume.id(), resume.motif(), resume.automatique(), resume.creeLe(),
                    resume.recus(), resume.cibleBannie());
        }
    }
}
