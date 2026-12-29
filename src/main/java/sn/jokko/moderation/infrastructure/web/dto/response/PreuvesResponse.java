package sn.jokko.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.model.PreuveGelee;
import sn.jokko.shared.domain.model.Tranche;

@Schema(name = "PreuvesGelees", description = "Une page de preuves gelées")
public record PreuvesResponse(
        @Schema(description = "Preuves, sans le contenu du chat") List<ElementResponse> elements,
        @Schema(description = "Numéro de page, à partir de 0", example = "0") int page,
        @Schema(description = "Éléments par page", example = "50") int taille,
        @Schema(description = "Éléments au total", example = "3") long total) {

    public static PreuvesResponse de(Tranche<PreuveGelee> tranche) {
        return new PreuvesResponse(tranche.elements().stream().map(ElementResponse::de).toList(),
                tranche.numero(), Tranche.TAILLE, tranche.total());
    }

    @Schema(name = "PreuveGelee", description = "Une preuve gelée de la liste")
    public record ElementResponse(
            @Schema(description = "Identifiant de l'alerte", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01") UUID id,
            @Schema(description = "Motif", example = "CHANTAGE") Motif motif,
            @Schema(description = "Date du signalement", example = "2026-12-25T20:00:00Z") Instant creeLe,
            @Schema(description = "Faux tant que l'alerte n'est pas traitée", example = "true") boolean traitee,
            @Schema(description = "Date où il faut de nouveau décider", example = "2028-12-25T20:00:00Z")
            Instant aRevoirLe) {

        static ElementResponse de(PreuveGelee preuve) {
            return new ElementResponse(
                    preuve.id(), preuve.motif(), preuve.creeLe(), preuve.traitee(), preuve.aRevoirLe());
        }
    }
}
