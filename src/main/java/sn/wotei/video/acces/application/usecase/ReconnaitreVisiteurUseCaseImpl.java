package sn.wotei.video.acces.application.usecase;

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

    @Override
    public Optional<Visiteur> reconnaitre(UUID visiteurId) {
        return visiteurs.trouver(visiteurId)
                .filter(visiteur -> visiteur.aAccepte(regles.versionEnVigueur()));
    }
}
