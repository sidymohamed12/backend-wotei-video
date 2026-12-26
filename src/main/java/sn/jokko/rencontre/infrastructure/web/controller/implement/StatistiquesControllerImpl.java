package sn.jokko.rencontre.infrastructure.web.controller.implement;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import sn.jokko.rencontre.domain.port.in.CompterEnLigneUseCase;
import sn.jokko.rencontre.infrastructure.web.controller.StatistiquesController;
import sn.jokko.rencontre.infrastructure.web.dto.response.EnLigneResponse;

@RestController
@RequiredArgsConstructor
public class StatistiquesControllerImpl implements StatistiquesController {

    private final CompterEnLigneUseCase compterEnLigne;

    @Override
    public ResponseEntity<EnLigneResponse> compterEnLigne() {
        return ResponseEntity.ok(new EnLigneResponse(compterEnLigne.compter()));
    }
}
