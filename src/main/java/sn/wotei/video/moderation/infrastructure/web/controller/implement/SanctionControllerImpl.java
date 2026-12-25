package sn.wotei.video.moderation.infrastructure.web.controller.implement;

import java.security.Principal;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import sn.wotei.video.moderation.domain.command.ContesterCommand;
import sn.wotei.video.moderation.domain.port.in.SanctionPersonnelleUseCase;
import sn.wotei.video.moderation.infrastructure.web.controller.SanctionController;
import sn.wotei.video.moderation.infrastructure.web.dto.request.ContesterRequest;
import sn.wotei.video.moderation.infrastructure.web.dto.response.SanctionResponse;

@RestController
@RequiredArgsConstructor
public class SanctionControllerImpl implements SanctionController {

    private final SanctionPersonnelleUseCase sanctions;

    @Override
    public List<SanctionResponse> consulter(Principal visiteur) {
        return sanctions.consulter(identifiant(visiteur)).map(SanctionResponse::de).stream().toList();
    }

    @Override
    public ResponseEntity<Void> contester(Principal visiteur, UUID sanctionId, ContesterRequest demande) {
        sanctions.contester(new ContesterCommand(identifiant(visiteur), sanctionId, demande.texte()));
        return ResponseEntity.noContent().build();
    }

    private static UUID identifiant(Principal visiteur) {
        return UUID.fromString(visiteur.getName());
    }
}
