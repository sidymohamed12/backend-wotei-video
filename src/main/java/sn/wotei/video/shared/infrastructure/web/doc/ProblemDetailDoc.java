package sn.wotei.video.shared.infrastructure.web.doc;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;

/** Documentation uniquement : forme d'une erreur de l'API. */
@Schema(name = "Erreur", description = "Erreur au format RFC 9457")
public record ProblemDetailDoc(
        @Schema(description = "Titre HTTP", example = "Forbidden") String title,
        @Schema(description = "Statut HTTP", example = "403") int status,
        @Schema(description = "Message lisible", example = "Accès refusé.") String detail,
        @Schema(description = "Code stable, à utiliser dans le front", example = "ACCES_REFUSE") String code,
        @Schema(description = "Identifiant de la requête, à donner au support",
                example = "1a88b694-dfa4-4fd6-a824-74fc07d61b88") String requestId,
        @Schema(description = "Champs invalides, pour une erreur 400 seulement") List<ChampDoc> erreurs) {

    @Schema(name = "ChampInvalide", description = "Champ refusé")
    public record ChampDoc(
            @Schema(description = "Nom du champ", example = "pays") String champ,
            @Schema(description = "Raison", example = "ne doit pas être vide") String message) {
    }
}
