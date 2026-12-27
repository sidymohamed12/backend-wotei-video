package sn.jokko.rencontre.domain.port.in;

import java.util.UUID;
import sn.jokko.rencontre.domain.model.Recherche;

public interface RejoindreFileUseCase {

    void rejoindre(UUID visiteurId, Recherche recherche);
}
