package sn.wotei.video.moderation.application.usecase;

import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import sn.wotei.video.moderation.application.service.EnregistrementSignalement;
import sn.wotei.video.moderation.application.service.EnregistrementSignalement.Resultat;
import sn.wotei.video.moderation.domain.command.SignalerCommand;
import sn.wotei.video.moderation.domain.model.Signalement;
import sn.wotei.video.moderation.domain.port.in.SignalerUseCase;
import sn.wotei.video.shared.domain.event.SanctionPrononcee;
import sn.wotei.video.shared.domain.event.SignalementEnregistre;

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
        resultat.sanction().ifPresent(sanction ->
                evenements.publishEvent(new SanctionPrononcee(sanction.visiteurId(), sanction.fin())));
        return resultat.signalement();
    }
}
