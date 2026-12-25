package sn.wotei.video.rencontre.application.usecase;

import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.wotei.video.rencontre.domain.model.Participation;
import sn.wotei.video.rencontre.domain.model.RaisonAnnoncee;
import sn.wotei.video.rencontre.domain.model.RaisonFin;
import sn.wotei.video.rencontre.domain.port.in.ReprendreUseCase;
import sn.wotei.video.rencontre.domain.port.in.TerminerRencontreUseCase;
import sn.wotei.video.rencontre.domain.port.out.FileAttentePort;
import sn.wotei.video.rencontre.domain.port.out.NotificationRencontrePort;
import sn.wotei.video.rencontre.domain.port.out.ReprisesPort;

@Service
@RequiredArgsConstructor
public class ReprendreUseCaseImpl implements ReprendreUseCase {

    private final FileAttentePort file;
    private final ReprisesPort reprises;
    private final NotificationRencontrePort notifications;
    private final TerminerRencontreUseCase terminerRencontre;

    @Override
    public void suspendre(UUID visiteurId) {
        file.quitter(visiteurId);
        file.participationEnCours(visiteurId).ifPresent(this::attendreReprise);
    }

    @Override
    public void reprendre(UUID visiteurId, UUID rencontreId) {
        Optional<Participation> enCours = file.participationEnCours(visiteurId)
                .filter(participation -> participation.rencontreId().equals(rencontreId));
        if (enCours.isEmpty()) {
            notifications.rencontreTerminee(visiteurId, rencontreId, RaisonAnnoncee.PAIR_DECONNECTE);
            return;
        }
        Participation participation = enCours.get();
        boolean etaitSuspendue = reprises.fermer(visiteurId, rencontreId);
        boolean pairPresent = !reprises.enCours(participation.pairId(), rencontreId);
        if (etaitSuspendue && pairPresent) {
            pairPresent = prevenirPair(participation);
        }
        notifications.repriseAcceptee(participation, pairPresent);
    }

    @Override
    public void renoncer(UUID visiteurId) {
        file.participationEnCours(visiteurId)
                .filter(participation -> reprises.fermer(visiteurId, participation.rencontreId()))
                .ifPresent(this::abandonner);
    }

    private void attendreReprise(Participation participation) {
        boolean nouvelle = reprises.ouvrir(
                participation.visiteurId(), participation.rencontreId(), () -> abandonner(participation));
        if (nouvelle) {
            notifications.pairInstable(participation.vueDuPair(), reprises.delai());
        }
    }

    /** Après un redémarrage du serveur, le pair n'est peut-être pas encore revenu : son délai commence ici. */
    private boolean prevenirPair(Participation participation) {
        boolean pairPresent = notifications.pairRevenu(participation.vueDuPair());
        if (!pairPresent) {
            attendreReprise(participation.vueDuPair());
        }
        return pairPresent;
    }

    private void abandonner(Participation participation) {
        terminerRencontre.terminer(
                participation.visiteurId(), participation.rencontreId(), RaisonFin.DECONNEXION);
    }
}
