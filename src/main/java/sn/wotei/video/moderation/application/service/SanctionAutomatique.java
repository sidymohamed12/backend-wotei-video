package sn.wotei.video.moderation.application.service;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import sn.wotei.video.moderation.domain.model.Sanction;
import sn.wotei.video.moderation.domain.port.out.SanctionRepository;
import sn.wotei.video.moderation.domain.port.out.SignalementRepository;
import sn.wotei.video.moderation.domain.service.PolitiqueSanction;

@Slf4j
@Service
@RequiredArgsConstructor
public class SanctionAutomatique {

    private final SignalementRepository signalements;
    private final SanctionRepository sanctions;
    private final PolitiqueSanction politique;

    /** À appeler après l'enregistrement du signalement, dans la même transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Sanction> evaluer(UUID visiteurId, Instant date) {
        sanctions.verrouiller(visiteurId);
        if (sanctions.enCours(visiteurId, date).isPresent()) {
            return Optional.empty();
        }
        long rapporteurs = signalements.compterRapporteursFiables(visiteurId, debutDuCompte(visiteurId, date));
        return politique.doitSanctionner(rapporteurs)
                ? Optional.of(prononcer(visiteurId, date))
                : Optional.empty();
    }

    /** Un signalement qui a déjà mené à une sanction ne compte pas une seconde fois. */
    private Instant debutDuCompte(UUID visiteurId, Instant date) {
        Instant fenetre = date.minus(politique.regles().fenetre());
        return sanctions.debutDerniere(visiteurId).filter(fenetre::isBefore).orElse(fenetre);
    }

    private Sanction prononcer(UUID visiteurId, Instant date) {
        long passees = sanctions.compterDepuis(visiteurId, date.minus(politique.regles().memoire()));
        Sanction sanction = politique.sanctionner(visiteurId, passees, date);
        sanctions.enregistrer(sanction);
        log.info("Sanction {} de rang {} prononcée", sanction.id(), sanction.rang());
        return sanction;
    }
}
