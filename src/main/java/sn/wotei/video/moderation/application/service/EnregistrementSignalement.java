package sn.wotei.video.moderation.application.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.wotei.video.moderation.domain.command.SignalerCommand;
import sn.wotei.video.moderation.domain.exception.RencontreInconnueException;
import sn.wotei.video.moderation.domain.exception.SignalementTardifException;
import sn.wotei.video.moderation.domain.model.Sanction;
import sn.wotei.video.moderation.domain.model.Signalement;
import sn.wotei.video.moderation.domain.port.out.SignalementRepository;
import sn.wotei.video.moderation.domain.service.PolitiqueSanction;
import sn.wotei.video.shared.domain.model.RencontrePassee;
import sn.wotei.video.shared.domain.port.out.RencontresPort;

/** Signalement, blocage et sanction éventuelle : tout est enregistré, ou rien. */
@Service
@RequiredArgsConstructor
public class EnregistrementSignalement {

    private final SignalementRepository signalements;
    private final RencontresPort rencontres;
    private final FiabiliteRapporteur fiabilite;
    private final SanctionAutomatique sanctionAutomatique;
    private final PolitiqueSanction politique;
    private final Clock clock;

    @Transactional
    public Resultat enregistrer(SignalerCommand command) {
        return dejaFait(command).orElseGet(() -> creer(command));
    }

    private Optional<Resultat> dejaFait(SignalerCommand command) {
        return signalements.trouver(command.rencontreId(), command.auteurId())
                .map(signalement -> new Resultat(signalement, Optional.empty()));
    }

    private Resultat creer(SignalerCommand command) {
        Instant date = clock.instant();
        RencontrePassee rencontre = rencontres.trouver(command.rencontreId(), command.auteurId())
                .orElseThrow(RencontreInconnueException::new);
        if (rencontre.termineeAvant(date.minus(politique.regles().delaiSignalement()))) {
            throw new SignalementTardifException();
        }
        Signalement signalement = new Signalement(UUID.randomUUID(), command.rencontreId(), command.auteurId(),
                rencontre.pairId(), command.motif(), fiabilite.estFiable(command.auteurId(), date), date);
        boolean nouveau = signalements.enregistrer(signalement, rencontre.messages());
        if (!nouveau) {
            return dejaFait(command).orElseThrow();
        }
        rencontres.bloquer(command.auteurId(), rencontre.pairId(), date);
        return new Resultat(signalement, sanctionAutomatique.evaluer(rencontre.pairId(), date));
    }

    /** @param sanction prononcée par ce signalement contre la personne signalée */
    public record Resultat(Signalement signalement, Optional<Sanction> sanction) {
    }
}
