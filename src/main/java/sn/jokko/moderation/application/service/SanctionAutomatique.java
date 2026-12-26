package sn.jokko.moderation.application.service;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import sn.jokko.moderation.domain.model.Sanction;
import sn.jokko.moderation.domain.model.Temoins;
import sn.jokko.moderation.domain.port.out.BannissementRepository;
import sn.jokko.moderation.domain.port.out.SanctionRepository;
import sn.jokko.moderation.domain.port.out.SignalementRepository;
import sn.jokko.moderation.domain.service.PolitiqueSanction;

@Slf4j
@Service
@RequiredArgsConstructor
public class SanctionAutomatique {

    /** Le même ordre envoyé deux fois finit un peu plus tard la seconde fois : ce n'est pas une prolongation. */
    private static final Duration DOUBLE_ENVOI = Duration.ofMinutes(1);

    private final SignalementRepository signalements;
    private final SanctionRepository sanctions;
    private final BannissementRepository bannissements;
    private final PolitiqueSanction politique;

    /** À appeler après l'enregistrement du signalement, dans la même transaction. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Sanction> evaluer(UUID visiteurId, Instant date) {
        sanctions.verrouiller(visiteurId);
        if (sanctions.enCours(visiteurId, date).isPresent()) {
            return Optional.empty();
        }
        Temoins temoins = signalements.compterTemoins(visiteurId, debutDuCompte(visiteurId, date));
        return politique.doitSanctionner(temoins)
                ? Optional.of(prononcer(visiteurId, date))
                : Optional.empty();
    }

    /** Décidée par l'administrateur sur un motif grave : durée propre aux cas graves. */
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Sanction> suspendreGravement(UUID visiteurId, String note, Instant date) {
        return suspendre(visiteurId, politique.regles().dureeGrave(), note, date);
    }

    /**
     * Décidée par l'administrateur, même après une suspension plus courte.
     * Vide si la personne est déjà suspendue au moins aussi longtemps.
     */
    @Transactional(propagation = Propagation.MANDATORY)
    public Optional<Sanction> suspendre(UUID visiteurId, Duration duree, String note, Instant date) {
        sanctions.verrouiller(visiteurId);
        Sanction sanction = politique.suspendre(visiteurId, sanctionsPassees(visiteurId, date), date, duree);
        boolean dejaSuspendu = sanctions.enCours(visiteurId, date)
                .filter(enCours -> !enCours.sanction().fin().plus(DOUBLE_ENVOI).isBefore(sanction.fin()))
                .isPresent();
        if (dejaSuspendu) {
            return Optional.empty();
        }
        enregistrer(sanction);
        bannissements.motiver(sanction.id(), note);
        return Optional.of(sanction);
    }

    /** Un signalement qui a déjà mené à une sanction ne compte pas une seconde fois. */
    private Instant debutDuCompte(UUID visiteurId, Instant date) {
        Instant fenetre = date.minus(politique.regles().fenetre());
        return sanctions.debutDerniere(visiteurId).filter(fenetre::isBefore).orElse(fenetre);
    }

    private Sanction prononcer(UUID visiteurId, Instant date) {
        return enregistrer(politique.bannir(visiteurId, sanctionsPassees(visiteurId, date), date));
    }

    private long sanctionsPassees(UUID visiteurId, Instant date) {
        return sanctions.compterDepuis(visiteurId, date.minus(politique.regles().memoire()));
    }

    private Sanction enregistrer(Sanction sanction) {
        sanctions.enregistrer(sanction);
        log.info("Sanction {} de rang {} prononcée", sanction.id(), sanction.rang());
        return sanction;
    }
}
