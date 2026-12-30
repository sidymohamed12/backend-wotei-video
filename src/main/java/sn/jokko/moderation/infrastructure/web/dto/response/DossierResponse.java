package sn.jokko.moderation.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import sn.jokko.moderation.domain.model.Dossier;
import sn.jokko.moderation.domain.model.Motif;

@Schema(name = "Dossier", description = "Un signalement et la copie du chat")
public record DossierResponse(
        @Schema(description = "Identifiant du signalement", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01")
        UUID signalementId,
        @Schema(description = "Motif", example = "HARCELEMENT") Motif motif,
        @Schema(description = "Vrai si l'auteur du signalement est fiable", example = "true") boolean auteurFiable,
        @Schema(description = "Note de nudité si une image a déclenché ou confirmé le signalement. L'image n'est pas gardée",
                example = "0.97", nullable = true) Double noteImage,
        @Schema(description = "Date du signalement", example = "2026-12-25T20:00:00Z") Instant creeLe,
        @Schema(description = "Messages, du plus ancien au plus récent") List<MessageResponse> messages) {

    public static DossierResponse de(Dossier dossier) {
        return new DossierResponse(dossier.signalementId(), dossier.motif(), dossier.auteurFiable(),
                dossier.noteImage(), dossier.creeLe(), dossier.messages().stream().map(MessageResponse::de).toList());
    }

    @Schema(name = "MessageDossier", description = "Message du chat")
    public record MessageResponse(
            @Schema(description = "Vrai si la personne signalée l'a écrit", example = "true") boolean deLaCible,
            @Schema(description = "Texte", example = "bonjour") String texte,
            @Schema(description = "Date", example = "2026-12-25T19:59:00Z") Instant envoyeLe) {

        static MessageResponse de(Dossier.Message message) {
            return new MessageResponse(message.deLaCible(), message.texte(), message.envoyeLe());
        }
    }
}
