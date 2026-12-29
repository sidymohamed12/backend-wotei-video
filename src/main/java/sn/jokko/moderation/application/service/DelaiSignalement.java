package sn.jokko.moderation.application.service;

import java.time.Clock;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.jokko.moderation.domain.service.PolitiqueSanction;
import sn.jokko.shared.domain.port.out.RencontresPort;
import sn.jokko.shared.domain.port.out.SignalablePort;

@Service
@RequiredArgsConstructor
public class DelaiSignalement implements SignalablePort {

    private final RencontresPort rencontres;
    private final PolitiqueSanction politique;
    private final Clock clock;

    @Override
    public boolean estSignalable(UUID visiteurId) {
        return rencontres.enRencontreDepuis(
                visiteurId, clock.instant().minus(politique.regles().delaiSignalement()));
    }
}
