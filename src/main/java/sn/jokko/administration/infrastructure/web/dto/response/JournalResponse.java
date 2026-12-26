package sn.jokko.administration.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import sn.jokko.administration.domain.model.LigneJournal;
import sn.jokko.shared.domain.model.Tranche;

@Schema(name = "Journal", description = "Une page du journal")
public record JournalResponse(
        @Schema(description = "Lignes, la plus récente d'abord") List<LigneResponse> elements,
        @Schema(description = "Numéro de page, à partir de 0", example = "0") int page,
        @Schema(description = "Éléments par page", example = "50") int taille,
        @Schema(description = "Éléments au total", example = "120") long total) {

    public static JournalResponse de(Tranche<LigneJournal> tranche) {
        return new JournalResponse(tranche.elements().stream().map(LigneResponse::de).toList(),
                tranche.numero(), Tranche.TAILLE, tranche.total());
    }

    @Schema(name = "LigneJournal", description = "Une lecture ou une décision")
    public record LigneResponse(
            @Schema(description = "Numéro", example = "42") long id,
            @Schema(description = "Ce qui a été fait", example = "BANNISSEMENT_LEVE") String action,
            @Schema(description = "Dossier concerné. Absent pour un réglage",
                    example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01", nullable = true) UUID cibleId,
            @Schema(description = "Date", example = "2026-12-26T20:00:00Z") Instant faitLe) {

        static LigneResponse de(LigneJournal ligne) {
            return new LigneResponse(ligne.id(), ligne.action(), ligne.cibleId(), ligne.faitLe());
        }
    }
}
