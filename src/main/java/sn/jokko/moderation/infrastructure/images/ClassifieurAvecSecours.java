package sn.jokko.moderation.infrastructure.images;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import sn.jokko.moderation.domain.port.out.ClassifieurImagePort;
import sn.jokko.shared.domain.exception.IndisponibleException;

/**
 * Analyse sur le second serveur, et sur celui-ci dès que le second ou la liaison tombe. Une seule image retente le second
 * toutes les 30 secondes, pour ne pas faire attendre les autres.
 */
@Slf4j
@RequiredArgsConstructor
public class ClassifieurAvecSecours implements ClassifieurImagePort {

    static final Duration PAUSE = Duration.ofSeconds(30);

    private final ClassifieurImagePort principal;
    private final ClassifieurImagePort secours;
    private final Clock clock;

    /** Moment du prochain essai pendant une panne. {@code null} quand le second serveur marche. */
    private final AtomicReference<Instant> prochainEssai = new AtomicReference<>();

    @Override
    public double noterNudite(byte[] jpeg) {
        if (!principalAEssayer()) {
            return secours.noterNudite(jpeg);
        }
        double note;
        try {
            note = principal.noterNudite(jpeg);
        } catch (AnalyseSurchargeeException exception) {
            // Reprendre ici le trop-plein ralentirait tout le site.
            signalerRetour();
            throw exception;
        } catch (IndisponibleException exception) {
            signalerPanne();
            return secours.noterNudite(jpeg);
        }
        signalerRetour();
        return note;
    }

    private boolean principalAEssayer() {
        Instant essai = prochainEssai.get();
        if (essai == null) {
            return true;
        }
        Instant maintenant = clock.instant();
        return !maintenant.isBefore(essai) && prochainEssai.compareAndSet(essai, maintenant.plus(PAUSE));
    }

    private void signalerPanne() {
        if (prochainEssai.getAndSet(clock.instant().plus(PAUSE)) == null) {
            log.warn("Second serveur d'analyse injoignable : les images sont analysées ici");
        }
    }

    private void signalerRetour() {
        if (prochainEssai.get() != null && prochainEssai.getAndSet(null) != null) {
            log.info("Second serveur d'analyse de retour");
        }
    }
}
