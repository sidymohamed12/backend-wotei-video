package sn.wotei.video.rencontre.infrastructure.reprise;

import jakarta.annotation.PreDestroy;
import java.time.Clock;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ScheduledFuture;
import org.springframework.scheduling.concurrent.SimpleAsyncTaskScheduler;
import org.springframework.stereotype.Component;
import sn.wotei.video.rencontre.domain.port.out.ReprisesPort;
import sn.wotei.video.rencontre.infrastructure.config.RencontreProperties;

/**
 * Délais en mémoire, comme les connexions : une seule instance (ADR 0004). Un redémarrage les efface, et le
 * retour des visiteurs les relance.
 */
@Component
public class MinuteriesReprise implements ReprisesPort {

    private final Map<Cle, ScheduledFuture<?>> minuteries = new ConcurrentHashMap<>();
    private final SimpleAsyncTaskScheduler planificateur = new SimpleAsyncTaskScheduler();
    private final Duration delai;
    private final Clock clock;

    public MinuteriesReprise(RencontreProperties properties, Clock clock) {
        this.delai = properties.delaiReprise();
        this.clock = clock;
        planificateur.setVirtualThreads(true);
        planificateur.setThreadNamePrefix("reprise-");
    }

    @Override
    public Duration delai() {
        return delai;
    }

    @Override
    public boolean ouvrir(UUID visiteurId, UUID rencontreId, Runnable siExpiree) {
        Cle cle = new Cle(visiteurId, rencontreId);
        ScheduledFuture<?> nouvelle = planificateur.schedule(() -> expirer(cle, siExpiree), clock.instant().plus(delai));
        if (minuteries.putIfAbsent(cle, nouvelle) != null) {
            nouvelle.cancel(false);
            return false;
        }
        return true;
    }

    @Override
    public boolean enCours(UUID visiteurId, UUID rencontreId) {
        return minuteries.containsKey(new Cle(visiteurId, rencontreId));
    }

    @Override
    public boolean fermer(UUID visiteurId, UUID rencontreId) {
        ScheduledFuture<?> minuterie = minuteries.remove(new Cle(visiteurId, rencontreId));
        if (minuterie == null) {
            return false;
        }
        minuterie.cancel(false);
        return true;
    }

    @PreDestroy
    void arreter() {
        planificateur.close();
    }

    /** Le retrait départage l'expiration et un retour de dernière seconde. */
    private void expirer(Cle cle, Runnable siExpiree) {
        if (minuteries.remove(cle) != null) {
            siExpiree.run();
        }
    }

    private record Cle(UUID visiteurId, UUID rencontreId) {
    }
}
