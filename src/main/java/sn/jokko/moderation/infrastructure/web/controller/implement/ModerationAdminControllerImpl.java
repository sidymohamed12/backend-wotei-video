package sn.jokko.moderation.infrastructure.web.controller.implement;

import java.net.URI;
import java.time.Duration;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import sn.jokko.moderation.domain.command.BannirCommand;
import sn.jokko.moderation.domain.command.LeverCommand;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.port.in.ConsulterModerationUseCase;
import sn.jokko.moderation.domain.port.in.GererBannissementUseCase;
import sn.jokko.moderation.infrastructure.web.controller.ModerationAdminController;
import sn.jokko.moderation.infrastructure.web.dto.request.BannirRequest;
import sn.jokko.moderation.infrastructure.web.dto.request.LeverRequest;
import sn.jokko.moderation.infrastructure.web.dto.response.AlerteDetailResponse;
import sn.jokko.moderation.infrastructure.web.dto.response.BannissementCreeResponse;
import sn.jokko.moderation.infrastructure.web.dto.response.BannissementDetailResponse;
import sn.jokko.moderation.infrastructure.web.dto.response.BannissementsResponse;
import sn.jokko.moderation.infrastructure.web.dto.response.SignalementsResponse;

@RestController
@RequiredArgsConstructor
public class ModerationAdminControllerImpl implements ModerationAdminController {

    private final ConsulterModerationUseCase moderation;
    private final GererBannissementUseCase bannissements;

    @Override
    public SignalementsResponse signalements(Motif motif, int page) {
        return SignalementsResponse.de(moderation.signalements(motif, page));
    }

    @Override
    public AlerteDetailResponse signalement(UUID id) {
        return AlerteDetailResponse.de(moderation.signalement(id));
    }

    @Override
    public ResponseEntity<BannissementCreeResponse> bannir(UUID id, BannirRequest demande) {
        UUID bannissement = bannissements.bannir(
                new BannirCommand(id, Duration.ofHours(demande.heures()), demande.note()));
        return ResponseEntity.created(URI.create("/api/v1/admin" + BANNISSEMENTS + "/" + bannissement))
                .body(new BannissementCreeResponse(bannissement));
    }

    @Override
    public BannissementsResponse bannissements(boolean enCours, int page) {
        return BannissementsResponse.de(moderation.bannissements(enCours, page));
    }

    @Override
    public BannissementDetailResponse bannissement(UUID id) {
        return BannissementDetailResponse.de(moderation.bannissement(id));
    }

    @Override
    public ResponseEntity<Void> lever(UUID id, LeverRequest demande) {
        bannissements.lever(new LeverCommand(id, demande.note()));
        return ResponseEntity.noContent().build();
    }
}
