package sn.jokko.administration.infrastructure.web.controller.implement;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;
import sn.jokko.administration.domain.port.in.ConsulterActiviteUseCase;
import sn.jokko.administration.infrastructure.web.controller.ActiviteAdminController;
import sn.jokko.administration.infrastructure.web.dto.response.JournalResponse;
import sn.jokko.administration.infrastructure.web.dto.response.StatistiquesResponse;

@RestController
@RequiredArgsConstructor
public class ActiviteAdminControllerImpl implements ActiviteAdminController {

    private final ConsulterActiviteUseCase activite;

    @Override
    public StatistiquesResponse statistiques(int jours) {
        return StatistiquesResponse.de(activite.statistiques(jours));
    }

    @Override
    public JournalResponse journal(int page) {
        return JournalResponse.de(activite.journal(page));
    }
}
