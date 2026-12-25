package sn.wotei.video.moderation.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import sn.wotei.video.moderation.domain.model.HistoriqueRapporteur;
import sn.wotei.video.moderation.domain.model.Sanction;
import sn.wotei.video.shared.domain.model.ActiviteVisiteur;

class PolitiqueSanctionTest {

    private static final Instant DEBUT = Instant.parse("2026-12-25T20:00:00Z");
    private static final List<Duration> DUREES =
            List.of(Duration.ofHours(24), Duration.ofDays(7), Duration.ofDays(30));

    private final PolitiqueSanction politique = new PolitiqueSanction(regles(3, DUREES));

    @ParameterizedTest
    @CsvSource({
        // ancienneté en h, conversations longues, rencontres récentes, signalements récents, suspendu, fiable
        "24, 3, 10, 1, false, true",
        "23, 3, 10, 1, false, false",
        "24, 2, 10, 1, false, false",
        "24, 3, 10, 1, true,  false",
        "24, 3, 12, 6, false, true",
        "24, 3, 11, 6, false, false",
        "24, 3, 5,  5, false, true"
    })
    void should_trust_only_known_visitors_who_do_not_report_everyone(
            long heures, long longues, long recentes, long signalements, boolean suspendu, boolean fiable) {
        HistoriqueRapporteur auteur = new HistoriqueRapporteur(
                Duration.ofHours(heures), new ActiviteVisiteur(longues, recentes), signalements, suspendu);

        assertThat(politique.estFiable(auteur)).isEqualTo(fiable);
    }

    @Test
    void should_sanction_from_third_reliable_reporter() {
        assertThat(politique.doitSanctionner(2)).isFalse();
        assertThat(politique.doitSanctionner(3)).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"0, 1, PT24H", "1, 2, P7D", "2, 3, P30D", "9, 3, P30D"})
    void should_lengthen_sanction_with_history(long passees, int rang, Duration duree) {
        Sanction sanction = politique.sanctionner(UUID.randomUUID(), passees, DEBUT);

        assertThat(sanction.rang()).isEqualTo(rang);
        assertThat(sanction.fin()).isEqualTo(DEBUT.plus(duree));
    }

    @Test
    void should_refuse_rules_that_would_sanction_nobody_or_everybody() {
        List<Duration> aucune = List.of();

        assertThatThrownBy(() -> regles(3, aucune)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> regles(0, DUREES)).isInstanceOf(IllegalArgumentException.class);
    }

    private static ReglesModeration regles(int seuil, List<Duration> durees) {
        return new ReglesModeration(
                Duration.ofMinutes(10), seuil, Duration.ofHours(24), Duration.ofDays(90), durees);
    }
}
