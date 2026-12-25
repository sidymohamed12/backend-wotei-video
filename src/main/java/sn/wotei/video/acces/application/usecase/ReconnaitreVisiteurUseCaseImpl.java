package sn.wotei.video.acces.application.usecase;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.wotei.video.acces.domain.model.Visiteur;
import sn.wotei.video.acces.domain.port.in.ReconnaitreVisiteurUseCase;
import sn.wotei.video.acces.domain.port.out.ReglesAccesPort;
import sn.wotei.video.acces.domain.port.out.VisiteurRepository;

@Service
@RequiredArgsConstructor
public class ReconnaitreVisiteurUseCaseImpl implements ReconnaitreVisiteurUseCase {

    private final VisiteurRepository visiteurs;
    private final ReglesAccesPort regles;
    private final Clock clock;

    @Override
    public Optional<Visiteur> reconnaitre(UUID visiteurId) {
        Optional<Visiteur> reconnu = visiteurs.trouver(visiteurId)
                .filter(visiteur -> visiteur.aAccepte(regles.versionEnVigueur()));
        reconnu.ifPresent(visiteur -> visiteurs.marquerVisite(visiteurId, clock.instant()));
        return reconnu;
    }
}
