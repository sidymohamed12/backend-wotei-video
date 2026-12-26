package sn.jokko.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import sn.jokko.moderation.domain.model.Bannissement;
import sn.jokko.shared.domain.model.Tranche;

@Schema(name = "Bannissements", description = "Une page de bannissements")
public record BannissementsResponse(
        @Schema(description = "Bannissements") List<BannissementResponse> elements,
        @Schema(description = "Numéro de page, à partir de 0", example = "0") int page,
        @Schema(description = "Éléments par page", example = "50") int taille,
        @Schema(description = "Éléments au total", example = "120") long total) {

    public static BannissementsResponse de(Tranche<Bannissement> tranche) {
        return new BannissementsResponse(tranche.elements().stream().map(BannissementResponse::de).toList(),
                tranche.numero(), Tranche.TAILLE, tranche.total());
    }
}
