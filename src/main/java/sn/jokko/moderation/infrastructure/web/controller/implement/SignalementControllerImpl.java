package sn.jokko.moderation.infrastructure.web.controller.implement;

import java.security.Principal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import sn.jokko.moderation.domain.command.SignalerCommand;
import sn.jokko.moderation.domain.port.in.SignalerUseCase;
import sn.jokko.moderation.infrastructure.web.controller.SignalementController;
import sn.jokko.moderation.infrastructure.web.dto.request.SignalerRequest;
import sn.jokko.moderation.infrastructure.web.dto.response.SignalementResponse;

@RestController
@RequiredArgsConstructor
public class SignalementControllerImpl implements SignalementController {

    private final SignalerUseCase signaler;

    @Override
    public ResponseEntity<SignalementResponse> signaler(Principal visiteur, SignalerRequest demande) {
        SignalerCommand commande =
                SignalerCommand.parPersonne(UUID.fromString(visiteur.getName()), demande.rencontreId(), demande.motif());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new SignalementResponse(signaler.signaler(commande).id()));
    }
}
