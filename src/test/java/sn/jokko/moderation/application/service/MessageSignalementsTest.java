package sn.jokko.moderation.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import sn.jokko.moderation.domain.model.ANotifier;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.model.SignalementRecu;

class MessageSignalementsTest {

    private static final Instant DATE = Instant.parse("2026-12-26T16:35:00Z");
    private static final int LIMITE_TELEGRAM = 4096;

    private final MessageSignalements redaction = new MessageSignalements(Clock.fixed(DATE, ZoneOffset.UTC));

    @Test
    void should_describe_each_report() {
        ANotifier nouveautes = new ANotifier(List.of(
                signalement(Motif.NUDITE, true, null),
                signalement(Motif.CHANTAGE, false, Instant.parse("2026-12-27T16:35:00Z"))), List.of(UUID.randomUUID()));

        assertThat(redaction.rediger(nouveautes)).isEqualTo("""
                Nouveaux signalements : 2
                - Nudité (vue par l'analyse d'image), le 26/12 à 16:35. Personne signalée 2 fois.
                - Chantage, le 26/12 à 16:35. Personne signalée 2 fois, bannie jusqu'au 27/12 à 16:35. \
                À traiter sur la page d'administration.
                Contestations à traiter sur la page d'administration : 1""");
    }

    @Test
    void should_fit_in_one_telegram_message() {
        List<SignalementRecu> beaucoup = Collections.nCopies(500, signalement(Motif.MINEUR, true, DATE));

        assertThat(redaction.rediger(new ANotifier(beaucoup, List.of())))
                .contains("Nouveaux signalements : 500", "- et 480 autres")
                .hasSizeLessThan(LIMITE_TELEGRAM);
    }

    @Test
    void should_name_every_reason() {
        for (Motif motif : Motif.values()) {
            assertThat(redaction.rediger(new ANotifier(List.of(signalement(motif, false, null)), List.of())))
                    .doesNotContain(motif.name());
        }
    }

    private static SignalementRecu signalement(Motif motif, boolean automatique, Instant banniJusqua) {
        return new SignalementRecu(UUID.randomUUID(), motif, automatique, DATE, 2, banniJusqua);
    }
}
