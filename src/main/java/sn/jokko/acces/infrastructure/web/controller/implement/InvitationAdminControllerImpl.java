package sn.jokko.acces.infrastructure.web.controller.implement;

import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import sn.jokko.acces.domain.command.CreerInvitationCommand;
import sn.jokko.acces.domain.model.InvitationCreee;
import sn.jokko.acces.domain.port.in.GererInvitationsUseCase;
import sn.jokko.acces.infrastructure.web.controller.InvitationAdminController;
import sn.jokko.acces.infrastructure.web.dto.request.CreerInvitationRequest;
import sn.jokko.acces.infrastructure.web.dto.request.ReserverSiteRequest;
import sn.jokko.acces.infrastructure.web.dto.response.InvitationCreeeResponse;
import sn.jokko.acces.infrastructure.web.dto.response.InvitationsResponse;

@RestController
@RequiredArgsConstructor
public class InvitationAdminControllerImpl implements InvitationAdminController {

    private final GererInvitationsUseCase invitations;

    @Override
    public InvitationsResponse consulter() {
        return InvitationsResponse.de(invitations.consulter());
    }

    @Override
    public ResponseEntity<InvitationCreeeResponse> creer(CreerInvitationRequest demande) {
        InvitationCreee creee = invitations.creer(new CreerInvitationCommand(
                demande.note().strip(), demande.utilisationsMax(), Duration.ofDays(demande.jours())));
        return ResponseEntity.status(HttpStatus.CREATED).body(new InvitationCreeeResponse(creee.id(), creee.code()));
    }

    @Override
    public ResponseEntity<Void> revoquer(UUID id) {
        invitations.revoquer(id);
        return ResponseEntity.noContent().build();
    }

    @Override
    public ResponseEntity<Void> reserver(ReserverSiteRequest demande) {
        invitations.reserver(demande.surInvitation());
        return ResponseEntity.noContent().build();
    }
}
