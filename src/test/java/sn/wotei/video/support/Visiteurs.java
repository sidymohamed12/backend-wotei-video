package sn.wotei.video.support;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Prépare en base des visiteurs et leurs rencontres passées. */
public class Visiteurs {

    private static final int CONVERSATIONS = 3;

    private final JdbcClient jdbc;

    public Visiteurs(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    public UUID nouveau() {
        return creer(Instant.now());
    }

    /** Assez ancien et assez actif pour que ses signalements comptent. */
    public UUID fiable() {
        UUID visiteur = creer(Instant.now().minus(Duration.ofDays(2)));
        for (int i = 0; i < CONVERSATIONS; i++) {
            rencontre(visiteur, nouveau(), Instant.now().minus(Duration.ofHours(30)));
        }
        return visiteur;
    }

    /** Une rencontre d'une minute, terminée à cette date. */
    public UUID rencontre(UUID a, UUID b, Instant fin) {
        UUID id = UUID.randomUUID();
        OffsetDateTime terminee = date(fin);
        OffsetDateTime demarree = terminee.minusMinutes(1);
        jdbc.sql("INSERT INTO rencontre (id, pays, demarree_le, terminee_le, raison_fin) VALUES (?, 'SN', ?, ?, 'SUIVANT')")
                .params(id, demarree, terminee).update();
        jdbc.sql("""
                        INSERT INTO participant_rencontre (rencontre_id, visiteur_id, role, rejoint_le, quitte_le)
                        VALUES (?, ?, 'INITIATEUR', ?, ?), (?, ?, 'REPONDANT', ?, ?)""")
                .params(id, a, demarree, terminee, id, b, demarree, terminee).update();
        return id;
    }

    private UUID creer(Instant date) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO visiteur (id, pays, regles_version, regles_acceptees_le, cree_le) VALUES (?, 'SN', '2026-12', ?, ?)")
                .params(id, date(date), date(date)).update();
        return id;
    }

    private static OffsetDateTime date(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
