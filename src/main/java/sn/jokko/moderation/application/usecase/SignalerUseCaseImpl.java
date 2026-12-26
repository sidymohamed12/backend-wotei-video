package sn.jokko.moderation.application.usecase;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import sn.jokko.moderation.application.service.EnregistrementSignalement;
import sn.jokko.moderation.application.service.EnregistrementSignalement.Resultat;
import sn.jokko.moderation.domain.command.SignalerCommand;
import sn.jokko.moderation.domain.model.Sanction;
import sn.jokko.moderation.domain.model.Signalement;
import sn.jokko.moderation.domain.port.in.SignalerUseCase;
import sn.jokko.shared.domain.event.PersonneSignalee;
import sn.jokko.shared.domain.event.SanctionPrononcee;
import sn.jokko.shared.domain.event.SignalementEnregistre;

/**
 * Volontairement sans transaction : les événements partent une fois tout enregistré et la connexion rendue.
 * Sinon, chaque signalement occuperait deux connexions, et quelques-uns en même temps bloqueraient le serveur.
 */
@Service
@RequiredArgsConstructor
public class SignalerUseCaseImpl implements SignalerUseCase {

    private final EnregistrementSignalement enregistrement;
    private final ApplicationEventPublisher evenements;

    @Override
    public Signalement signaler(SignalerCommand command) {
        Resultat resultat = enregistrement.enregistrer(command);
        // Republié au rejeu : la rencontre se termine si le premier essai s'était arrêté après l'enregistrement.
        evenements.publishEvent(new SignalementEnregistre(command.rencontreId(), command.auteurId()));
        // Ensuite seulement, sinon la rencontre serait notée comme une simple déconnexion.
        prevenirCible(resultat);
        return resultat.signalement();
    }

    /** La suspension s'annonce elle-même : un seul message dans les deux cas, et aucun au rejeu. */
    private void prevenirCible(Resultat resultat) {
        if (resultat.sanction().isPresent()) {
            Sanction sanction = resultat.sanction().get();
            evenements.publishEvent(new SanctionPrononcee(sanction.visiteurId(), sanction.fin()));
        } else if (resultat.nouveau()) {
            evenements.publishEvent(new PersonneSignalee(resultat.signalement().cibleId()));
        }
    }
}
