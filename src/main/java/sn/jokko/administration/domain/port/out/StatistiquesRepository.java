package sn.jokko.administration.domain.port.out;

import java.time.Instant;
import java.time.LocalDate;
import sn.jokko.administration.domain.model.Statistiques;

public interface StatistiquesRepository {

    /** @param premier premier jour compté, dans le fuseau de l'application */
    Statistiques calculer(LocalDate premier, Instant maintenant);
}
