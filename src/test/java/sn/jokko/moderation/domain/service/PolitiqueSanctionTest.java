package sn.jokko.moderation.domain.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import sn.jokko.moderation.domain.model.HistoriqueRapporteur;
import sn.jokko.moderation.domain.model.Sanction;
import sn.jokko.moderation.domain.model.Temoins;
import sn.jokko.moderation.domain.model.VerdictImage;
import sn.jokko.shared.domain.model.ActiviteVisiteur;

class PolitiqueSanctionTest {

    private static final Instant DEBUT = Instant.parse("2026-12-25T20:00:00Z");
    private static final List<Duration> DUREES =
            List.of(Duration.ofHours(24), Duration.ofDays(7), Duration.ofDays(30));

    private final PolitiqueSanction politique = new PolitiqueSanction(
            regles(3, DUREES), new ReglesImages(0.5, 0.9, 2));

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
        assertThat(politique.doitSanctionner(new Temoins(2, 0))).isFalse();
        assertThat(politique.doitSanctionner(new Temoins(3, 0))).isTrue();
    }

    @Test
    void should_sanction_from_second_reliable_image_but_never_on_one() {
        assertThat(politique.doitSanctionner(new Temoins(1, 1))).isFalse();
        assertThat(politique.doitSanctionner(new Temoins(2, 2))).isTrue();
    }

    @ParameterizedTest
    @CsvSource({"0, SURE", "0.49, SURE", "0.5, DOUTEUSE", "0.89, DOUTEUSE", "0.9, NUDITE", "1, NUDITE"})
    void should_judge_image_from_its_score(double note, VerdictImage verdict) {
        assertThat(politique.juger(note)).isEqualTo(verdict);
    }

    @ParameterizedTest
    @CsvSource({"0, 0.9, 2", "0.9, 0.5, 2", "0.5, 1.1, 2", "0.5, 0.9, 0"})
    void should_refuse_inconsistent_image_rules(double flou, double nudite, int temoins) {
        assertThatThrownBy(() -> new ReglesImages(flou, nudite, temoins))
                .isInstanceOf(IllegalArgumentException.class);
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
