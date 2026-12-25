package sn.wotei.video.rencontre.application.usecase;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import sn.wotei.video.rencontre.domain.exception.PaysFermeException;
import sn.wotei.video.rencontre.domain.model.Participation;
import sn.wotei.video.rencontre.domain.model.RaisonAnnoncee;
import sn.wotei.video.rencontre.domain.model.RaisonFin;
import sn.wotei.video.rencontre.domain.port.in.MaintenirPresenceUseCase;
import sn.wotei.video.rencontre.domain.port.in.RejoindreFileUseCase;
import sn.wotei.video.rencontre.domain.port.in.TerminerRencontreUseCase;
import sn.wotei.video.rencontre.domain.port.out.FileAttentePort;
import sn.wotei.video.rencontre.domain.port.out.NotificationRencontrePort;
import sn.wotei.video.rencontre.domain.port.out.PaysOuvertPort;
import sn.wotei.video.rencontre.domain.port.out.RencontreRepository;

@Slf4j
@Service
@RequiredArgsConstructor
public class RejoindreFileUseCaseImpl implements RejoindreFileUseCase, MaintenirPresenceUseCase {

    private final FileAttentePort file;
    private final PaysOuvertPort paysOuverts;
    private final RencontreRepository rencontres;
    private final NotificationRencontrePort notifications;
    private final TerminerRencontreUseCase terminerRencontre;
    private final Clock clock;

    @Override
    public void rejoindre(UUID visiteurId, String pays) {
        if (!paysOuverts.estOuvert(pays)) {
            throw new PaysFermeException();
        }
        if (file.participationEnCours(visiteurId).isPresent()) {
            return;
        }
        // Annoncé avant l'appariement : le message ne peut pas arriver après « trouvé ».
        notifications.enAttente(visiteurId);
        tenterAppariement(visiteurId, pays);
    }

    @Override
    public void maintenir(UUID visiteurId) {
        file.prolonger(visiteurId).ifPresent(pays -> tenterAppariement(visiteurId, pays));
    }

    private void tenterAppariement(UUID visiteurId, String pays) {
        Optional<Participation> trouvee = file.apparier(visiteurId, pays, UUID.randomUUID());
        trouvee.ifPresent(this::demarrer);
    }

    private void demarrer(Participation participation) {
        try {
            rencontres.enregistrer(participation, clock.instant());
        } catch (RuntimeException exception) {
            log.error("Rencontre non enregistrée, les deux visiteurs sont libérés", exception);
            annuler(participation);
            return;
        }
        notifications.appariementTrouve(participation);
        boolean pairPresent = notifications.appariementTrouve(participation.vueDuPair());
        if (!pairPresent) {
            terminerRencontre.terminer(
                    participation.pairId(), participation.rencontreId(), RaisonFin.DECONNEXION);
        }
    }

    private void annuler(Participation participation) {
        file.liberer(participation, true);
        notifications.rencontreTerminee(
                participation.visiteurId(), participation.rencontreId(), RaisonAnnoncee.ERREUR_SERVEUR);
        notifications.rencontreTerminee(
                participation.pairId(), participation.rencontreId(), RaisonAnnoncee.ERREUR_SERVEUR);
    }
}
