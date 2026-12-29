package sn.jokko.moderation.infrastructure.web.controller.implement;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import sn.jokko.moderation.domain.command.ReexaminerCommand;
import sn.jokko.moderation.domain.port.in.GererPreuvesUseCase;
import sn.jokko.moderation.infrastructure.web.controller.PreuveAdminController;
import sn.jokko.moderation.infrastructure.web.dto.request.ReexaminerRequest;
import sn.jokko.moderation.infrastructure.web.dto.response.PreuvesResponse;

@RestController
@RequiredArgsConstructor
public class PreuveAdminControllerImpl implements PreuveAdminController {

    private final GererPreuvesUseCase preuves;

    @Override
    public PreuvesResponse lister(int page) {
        return PreuvesResponse.de(preuves.lister(page));
    }

    @Override
    public ResponseEntity<Void> reexaminer(UUID id, ReexaminerRequest demande) {
        preuves.reexaminer(new ReexaminerCommand(id, demande.note(), demande.conserver()));
        return ResponseEntity.noContent().build();
    }
}
