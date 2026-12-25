package sn.wotei.video.moderation.application.service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.wotei.video.moderation.domain.model.HistoriqueRapporteur;
import sn.wotei.video.moderation.domain.port.out.SignalementRepository;
import sn.wotei.video.moderation.domain.service.PolitiqueSanction;
import sn.wotei.video.shared.domain.model.ActiviteVisiteur;
import sn.wotei.video.shared.domain.port.out.PremiereVisitePort;
import sn.wotei.video.shared.domain.port.out.RencontresPort;
import sn.wotei.video.shared.domain.port.out.SuspensionPort;

/** Rassemble ce que l'on sait de l'auteur d'un signalement, puis applique la politique. */
@Service
@RequiredArgsConstructor
public class FiabiliteRapporteur {

    private final PremiereVisitePort visites;
    private final RencontresPort rencontres;
    private final SignalementRepository signalements;
    private final SuspensionPort suspensions;
    private final PolitiqueSanction politique;

    public boolean estFiable(UUID auteurId, Instant date) {
        Instant depuis = date.minus(politique.regles().fenetre());
        Duration anciennete = visites.premiereVisite(auteurId)
                .map(premiere -> Duration.between(premiere, date))
                .orElse(Duration.ZERO);
        ActiviteVisiteur activite =
                rencontres.activite(auteurId, PolitiqueSanction.CONVERSATION_LONGUE, depuis);
        return politique.estFiable(new HistoriqueRapporteur(
                anciennete,
                activite,
                signalements.compterDe(auteurId, depuis) + 1,
                suspensions.suspenduJusqua(auteurId).isPresent()));
    }
}
