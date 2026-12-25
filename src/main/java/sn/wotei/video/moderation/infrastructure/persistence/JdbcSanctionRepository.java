package sn.wotei.video.moderation.infrastructure.persistence;

import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sn.wotei.video.moderation.domain.model.Sanction;
import sn.wotei.video.moderation.domain.model.SanctionEnCours;
import sn.wotei.video.moderation.domain.port.out.SanctionRepository;
import sn.wotei.video.shared.domain.port.out.SuspensionPort;

@Repository
@RequiredArgsConstructor
public class JdbcSanctionRepository implements SanctionRepository, SuspensionPort {

    private final JdbcClient jdbc;
    private final Clock clock;

    @Override
    public void verrouiller(UUID visiteurId) {
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(?, 0))")
                .param("sanction:" + visiteurId)
                .query()
                .singleRow();
    }

    @Override
    public Optional<SanctionEnCours> enCours(UUID visiteurId, Instant date) {
        return jdbc.sql("""
                        SELECT s.id, s.visiteur_id, s.rang, s.debut, s.fin, c.id IS NOT NULL AS contestee
                        FROM sanction s LEFT JOIN contestation c ON c.sanction_id = s.id
                        WHERE s.visiteur_id = ? AND s.fin > ? AND s.levee_le IS NULL
                        ORDER BY s.fin DESC LIMIT 1""")
                .params(visiteurId, date(date))
                .query((ligne, numero) -> new SanctionEnCours(
                        new Sanction(
                                ligne.getObject("id", UUID.class),
                                ligne.getObject("visiteur_id", UUID.class),
                                ligne.getInt("rang"),
                                ligne.getObject("debut", OffsetDateTime.class).toInstant(),
                                ligne.getObject("fin", OffsetDateTime.class).toInstant()),
                        ligne.getBoolean("contestee")))
                .optional();
    }

    @Override
    public Optional<Instant> suspenduJusqua(UUID visiteurId) {
        return enCours(visiteurId, clock.instant()).map(enCours -> enCours.sanction().fin());
    }

    @Override
    public Optional<Instant> debutDerniere(UUID visiteurId) {
        return jdbc.sql("SELECT debut FROM sanction WHERE visiteur_id = ? ORDER BY debut DESC LIMIT 1")
                .param(visiteurId)
                .query(OffsetDateTime.class)
                .optional()
                .map(OffsetDateTime::toInstant);
    }

    @Override
    public long compterDepuis(UUID visiteurId, Instant depuis) {
        return jdbc.sql("SELECT count(*) FROM sanction WHERE visiteur_id = ? AND debut >= ? AND levee_le IS NULL")
                .params(visiteurId, date(depuis))
                .query(Long.class)
                .single();
    }

    @Override
    public void enregistrer(Sanction sanction) {
        jdbc.sql("INSERT INTO sanction (id, visiteur_id, rang, debut, fin) VALUES (?, ?, ?, ?, ?)")
                .params(sanction.id(), sanction.visiteurId(), sanction.rang(),
                        date(sanction.debut()), date(sanction.fin()))
                .update();
    }

    @Override
    public boolean contester(UUID sanctionId, String texte, Instant date) {
        return jdbc.sql("""
                        INSERT INTO contestation (id, sanction_id, texte, statut, cree_le)
                        VALUES (?, ?, ?, 'OUVERTE', ?)
                        ON CONFLICT (sanction_id) DO NOTHING""")
                .params(UUID.randomUUID(), sanctionId, texte, date(date))
                .update() == 1;
    }

    private static OffsetDateTime date(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
