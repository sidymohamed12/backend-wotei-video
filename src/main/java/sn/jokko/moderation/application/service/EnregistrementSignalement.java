package sn.jokko.moderation.application.service;

import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.jokko.moderation.domain.command.SignalerCommand;
import sn.jokko.moderation.domain.exception.RencontreInconnueException;
import sn.jokko.moderation.domain.exception.SignalementTardifException;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.model.Sanction;
import sn.jokko.moderation.domain.model.Signalement;
import sn.jokko.moderation.domain.port.out.SignalementRepository;
import sn.jokko.moderation.domain.service.PolitiqueSanction;
import sn.jokko.shared.domain.model.RencontrePassee;
import sn.jokko.shared.domain.port.out.RencontresPort;

/**
 * Signalement et sanction éventuelle : tout est enregistré, ou rien. Les deux personnes peuvent se recroiser,
 * quelle que soit l'origine du signalement (ADR 0020).
 */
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
                .map(signalement -> new Resultat(signalement, false, completer(signalement, command)));
    }

    /**
     * Une image vue après coup confirme un signalement pour nudité (ADR 0028). Il ne compte toujours qu'une fois, et la
     * fiabilité de son auteur reste celle du moment où il l'a fait.
     */
    private Optional<Sanction> completer(Signalement signalement, SignalerCommand command) {
        boolean confirme = command.noteImage() != null
                && signalement.motif() == Motif.NUDITE
                && signalements.releverNote(signalement.id(), command.noteImage());
        return confirme ? sanctionAutomatique.evaluer(signalement.cibleId(), clock.instant()) : Optional.empty();
    }

    private Resultat creer(SignalerCommand command) {
        Instant date = clock.instant();
        RencontrePassee rencontre = rencontres.trouver(command.rencontreId(), command.auteurId())
                .orElseThrow(RencontreInconnueException::new);
        if (rencontre.termineeAvant(date.minus(politique.regles().delaiSignalement()))) {
            throw new SignalementTardifException();
        }
        Signalement signalement = new Signalement(UUID.randomUUID(), command.rencontreId(), command.auteurId(),
                rencontre.pairId(), command.motif(), fiabilite.estFiable(command.auteurId(), date),
                command.noteImage(), date);
        boolean nouveau = signalements.enregistrer(signalement, rencontre.messages());
        if (!nouveau) {
            return dejaFait(command).orElseThrow();
        }
        return new Resultat(signalement, true, sanctionAutomatique.evaluer(rencontre.pairId(), date));
    }

    /**
     * @param nouveau  faux si ce signalement existait déjà
     * @param sanction prononcée contre la personne signalée, par ce signalement ou par l'image qui le confirme
     */
    public record Resultat(Signalement signalement, boolean nouveau, Optional<Sanction> sanction) {
    }
}
