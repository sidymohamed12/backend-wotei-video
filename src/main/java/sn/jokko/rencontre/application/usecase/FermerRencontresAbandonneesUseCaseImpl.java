package sn.jokko.rencontre.application.usecase;

import java.time.Clock;
import java.time.Instant;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import sn.jokko.rencontre.domain.model.RaisonFin;
import sn.jokko.rencontre.domain.model.RencontreOuverte;
import sn.jokko.rencontre.domain.port.in.FermerRencontresAbandonneesUseCase;
import sn.jokko.rencontre.domain.port.out.FileAttentePort;
import sn.jokko.rencontre.domain.port.out.RencontreRepository;

/**
 * Après un arrêt du serveur, une rencontre que personne ne reprend n'a plus ni connexion ni minuterie pour la terminer.
 * L'état en direct, prolongé à chaque signe de vie, dit s'il reste quelqu'un dedans.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class FermerRencontresAbandonneesUseCaseImpl implements FermerRencontresAbandonneesUseCase {

    private final RencontreRepository rencontres;
    private final FileAttentePort file;
    private final Clock clock;

    @Override
    public int fermer() {
        // L'état oublié prouve que le dernier signe de vie remonte au moins à cette date : c'est la fin retenue.
        Instant dernierSigne = clock.instant().minus(file.dureeEtat());
        int fermees = (int) rencontres.ouvertesAvant(dernierSigne).stream()
                .filter(this::estAbandonnee)
                .filter(rencontre -> rencontres.terminer(rencontre.id(), RaisonFin.ERREUR_SERVEUR, dernierSigne))
                .count();
        if (fermees > 0) {
            log.info("{} rencontres abandonnées fermées", fermees);
        }
        return fermees;
    }

    private boolean estAbandonnee(RencontreOuverte rencontre) {
        return rencontre.participants().stream()
                .flatMap(visiteur -> file.participationEnCours(visiteur).stream())
                .noneMatch(participation -> participation.rencontreId().equals(rencontre.id()));
    }
}
