package sn.wotei.video.moderation.infrastructure.web.controller.implement;

import java.security.Principal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import sn.wotei.video.moderation.domain.command.SignalerCommand;
import sn.wotei.video.moderation.domain.port.in.SignalerUseCase;
import sn.wotei.video.moderation.infrastructure.web.controller.SignalementController;
import sn.wotei.video.moderation.infrastructure.web.dto.request.SignalerRequest;
import sn.wotei.video.moderation.infrastructure.web.dto.response.SignalementResponse;

@RestController
@RequiredArgsConstructor
public class SignalementControllerImpl implements SignalementController {

    private final SignalerUseCase signaler;

    @Override
    public ResponseEntity<SignalementResponse> signaler(Principal visiteur, SignalerRequest demande) {
        SignalerCommand commande =
                new SignalerCommand(UUID.fromString(visiteur.getName()), demande.rencontreId(), demande.motif());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new SignalementResponse(signaler.signaler(commande).id()));
    }
}
