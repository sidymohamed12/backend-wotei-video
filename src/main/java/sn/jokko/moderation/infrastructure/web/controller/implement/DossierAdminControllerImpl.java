package sn.jokko.moderation.infrastructure.web.controller.implement;

import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import sn.jokko.moderation.domain.command.DeciderCommand;
import sn.jokko.moderation.domain.command.TraiterAlerteCommand;
import sn.jokko.moderation.domain.port.in.ConsulterDossiersUseCase;
import sn.jokko.moderation.domain.port.in.DeciderUseCase;
import sn.jokko.moderation.infrastructure.web.controller.DossierAdminController;
import sn.jokko.moderation.infrastructure.web.dto.request.DeciderRequest;
import sn.jokko.moderation.infrastructure.web.dto.request.TraiterAlerteRequest;
import sn.jokko.moderation.infrastructure.web.dto.response.AlerteDetailResponse;
import sn.jokko.moderation.infrastructure.web.dto.response.AlerteResponse;
import sn.jokko.moderation.infrastructure.web.dto.response.ContestationDetailResponse;
import sn.jokko.moderation.infrastructure.web.dto.response.ContestationResponse;

@RestController
@RequiredArgsConstructor
public class DossierAdminControllerImpl implements DossierAdminController {

    private final ConsulterDossiersUseCase dossiers;
    private final DeciderUseCase decisions;

    @Override
    public List<AlerteResponse> alertes(boolean traitees) {
        return dossiers.alertes(traitees).stream().map(AlerteResponse::de).toList();
    }

    @Override
    public AlerteDetailResponse alerte(UUID id) {
        return AlerteDetailResponse.de(dossiers.alerte(id));
    }

    @Override
    public ResponseEntity<Void> traiter(UUID id, TraiterAlerteRequest demande) {
        decisions.traiterAlerte(
                new TraiterAlerteCommand(id, demande.note(), demande.suspendre(), demande.conserver()));
        return ResponseEntity.noContent().build();
    }

    @Override
    public List<ContestationResponse> contestations(boolean ouvertes) {
        return dossiers.contestations(ouvertes).stream().map(ContestationResponse::de).toList();
    }

    @Override
    public ContestationDetailResponse contestation(UUID id) {
        return ContestationDetailResponse.de(dossiers.contestation(id));
    }

    @Override
    public ResponseEntity<Void> decider(UUID id, DeciderRequest demande) {
        decisions.deciderContestation(new DeciderCommand(id, demande.decision(), demande.note()));
        return ResponseEntity.noContent().build();
    }
}
