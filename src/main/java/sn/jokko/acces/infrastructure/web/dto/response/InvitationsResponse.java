package sn.jokko.acces.infrastructure.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import sn.jokko.acces.domain.model.Invitation;
import sn.jokko.acces.domain.model.ReglagesInvitation;

@Schema(name = "Invitations", description = "Réglage du site et codes d'invitation")
public record InvitationsResponse(
        @Schema(description = "Vrai si un nouveau visiteur doit donner un code", example = "true")
        boolean surInvitation,
        @Schema(description = "Vrai si la configuration du serveur l'exige", example = "false")
        boolean imposeParServeur,
        @Schema(description = "Invitations, la plus récente d'abord") List<InvitationResponse> invitations) {

    public static InvitationsResponse de(ReglagesInvitation reglages) {
        return new InvitationsResponse(reglages.surInvitation(), reglages.imposeParServeur(),
                reglages.invitations().stream().map(InvitationResponse::de).toList());
    }

    @Schema(name = "Invitation", description = "Un code, sans sa valeur")
    public record InvitationResponse(
            @Schema(description = "Identifiant", example = "0b0f7c1e-52a5-4c11-9a53-6f1f0f6f7a01") UUID id,
            @Schema(description = "Note", example = "Amis de Dakar") String note,
            @Schema(description = "Utilisations possibles", example = "20") int utilisationsMax,
            @Schema(description = "Utilisations faites", example = "3") int utilisations,
            @Schema(description = "Création", example = "2026-12-26T20:00:00Z") Instant creeLe,
            @Schema(description = "Fin de validité", example = "2027-01-25T20:00:00Z") Instant expireLe,
            @Schema(description = "Date du retrait", example = "2026-12-27T20:00:00Z", nullable = true)
            Instant revoqueeLe) {

        static InvitationResponse de(Invitation invitation) {
            return new InvitationResponse(invitation.id(), invitation.note(), invitation.utilisationsMax(),
                    invitation.utilisations(), invitation.creeLe(), invitation.expireLe(), invitation.revoqueeLe());
        }
    }
}
