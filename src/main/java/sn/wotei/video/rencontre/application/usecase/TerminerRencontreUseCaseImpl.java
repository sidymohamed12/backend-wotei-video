package sn.wotei.video.rencontre.application.usecase;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.wotei.video.rencontre.domain.model.Participation;
import sn.wotei.video.rencontre.domain.model.RaisonFin;
import sn.wotei.video.rencontre.domain.port.in.QuitterUseCase;
import sn.wotei.video.rencontre.domain.port.in.TerminerRencontreUseCase;
import sn.wotei.video.rencontre.domain.port.out.FileAttentePort;
import sn.wotei.video.rencontre.domain.port.out.NotificationRencontrePort;
import sn.wotei.video.rencontre.domain.port.out.RencontreRepository;
import sn.wotei.video.rencontre.domain.port.out.ReprisesPort;

@Service
@RequiredArgsConstructor
public class TerminerRencontreUseCaseImpl implements TerminerRencontreUseCase, QuitterUseCase {

    private final FileAttentePort file;
    private final RencontreRepository rencontres;
    private final NotificationRencontrePort notifications;
    private final ReprisesPort reprises;
    private final Clock clock;

    /** Rejouable. Un appel en retard sur une ancienne rencontre ne touche jamais la nouvelle. */
    @Override
    public void terminer(UUID visiteurId, UUID rencontreId, RaisonFin raison) {
        Optional<Participation> enCours = file.participationEnCours(visiteurId)
                .filter(participation -> participation.rencontreId().equals(rencontreId));
        enCours.ifPresent(participation -> cloturer(participation, raison));
        notifications.rencontreTerminee(visiteurId, rencontreId, raison.pourSoi());
    }

    @Override
    public void quitterFile(UUID visiteurId) {
        file.quitter(visiteurId);
    }

    @Override
    public void deconnecter(UUID visiteurId) {
        file.quitter(visiteurId);
        file.participationEnCours(visiteurId)
                .ifPresent(participation -> cloturer(participation, RaisonFin.DECONNEXION));
    }

    private void cloturer(Participation participation, RaisonFin raison) {
        boolean premierAppel = rencontres.terminer(participation.rencontreId(), raison, clock.instant());
        file.liberer(participation, raison.eviteDeSeRetrouver());
        reprises.fermer(participation.visiteurId(), participation.rencontreId());
        reprises.fermer(participation.pairId(), participation.rencontreId());
        if (premierAppel) {
            notifications.rencontreTerminee(
                    participation.pairId(), participation.rencontreId(), raison.pourLePair());
        }
    }
}
