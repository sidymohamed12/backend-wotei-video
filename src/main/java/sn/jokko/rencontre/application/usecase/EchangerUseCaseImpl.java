package sn.jokko.rencontre.application.usecase;

import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.jokko.rencontre.domain.exception.RencontreInactiveException;
import sn.jokko.rencontre.domain.model.AccesIce;
import sn.jokko.rencontre.domain.model.Participation;
import sn.jokko.rencontre.domain.port.in.ObtenirAccesIceUseCase;
import sn.jokko.rencontre.domain.port.in.TrouverPairUseCase;
import sn.jokko.rencontre.domain.port.out.FileAttentePort;
import sn.jokko.rencontre.domain.port.out.ServeursIcePort;

@Service
@RequiredArgsConstructor
public class EchangerUseCaseImpl implements TrouverPairUseCase, ObtenirAccesIceUseCase {

    private final FileAttentePort file;
    private final ServeursIcePort serveursIce;

    @Override
    public UUID pairDe(UUID visiteurId, UUID rencontreId) {
        return file.participationEnCours(visiteurId)
                .filter(participation -> participation.rencontreId().equals(rencontreId))
                .map(Participation::pairId)
                .orElseThrow(RencontreInactiveException::new);
    }

    /** Le relais est payant : ses identifiants ne sont donnés qu'à un visiteur réellement en rencontre. */
    @Override
    public AccesIce obtenir(UUID visiteurId, UUID rencontreId) {
        pairDe(visiteurId, rencontreId);
        return serveursIce.creerAcces();
    }
}
