package sn.jokko.moderation.infrastructure.persistence;

import java.sql.Types;
import java.time.Clock;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sn.jokko.moderation.domain.model.Sanction;
import sn.jokko.moderation.domain.model.SanctionEnCours;
import sn.jokko.moderation.domain.port.out.SanctionRepository;
import sn.jokko.shared.domain.port.out.AdresseVisiteurPort;
import sn.jokko.shared.domain.port.out.SuspensionPort;

@Repository
@RequiredArgsConstructor
public class JdbcSanctionRepository implements SanctionRepository, SuspensionPort {

    private static final String VISITEUR = "visiteur";
    private static final String IP = "ip";
    private static final String DATE = "date";
    private static final String CONCERNE = "(s.visiteur_id = :visiteur OR s.ip = :ip)";

    private final JdbcClient jdbc;
    private final AdresseVisiteurPort adresses;
    private final Clock clock;

    @Override
    public void verrouiller(UUID visiteurId) {
        jdbc.sql("SELECT pg_advisory_xact_lock(hashtextextended(?, 0))")
                .param("sanction:" + adresses.empreinteDe(visiteurId).orElseGet(visiteurId::toString))
                .query()
                .singleRow();
    }

    @Override
    public Optional<SanctionEnCours> enCours(UUID visiteurId, Instant date) {
        return concernant(visiteurId, """
                        SELECT s.id, s.visiteur_id, s.rang, s.debut, s.fin, c.id IS NOT NULL AS contestee
                        FROM sanction s LEFT JOIN contestation c ON c.sanction_id = s.id
                        WHERE s.fin > :date AND s.levee_le IS NULL AND %s
                        ORDER BY s.fin DESC LIMIT 1""")
                .param(DATE, date(date))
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
        return concernant(visiteurId, "SELECT s.debut FROM sanction s WHERE %s ORDER BY s.debut DESC LIMIT 1")
                .query(OffsetDateTime.class)
                .optional()
                .map(OffsetDateTime::toInstant);
    }

    @Override
    public long compterDepuis(UUID visiteurId, Instant depuis) {
        return concernant(visiteurId,
                "SELECT count(*) FROM sanction s WHERE s.debut >= :date AND s.levee_le IS NULL AND %s")
                .param(DATE, date(depuis))
                .query(Long.class)
                .single();
    }

    @Override
    public void enregistrer(Sanction sanction) {
        jdbc.sql("INSERT INTO sanction (id, visiteur_id, ip, rang, debut, fin) VALUES (?, ?, ?, ?, ?, ?)")
                .params(sanction.id(), sanction.visiteurId(), ip(sanction.visiteurId()), sanction.rang(),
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

    /** Le visiteur lui-même, ou quiconque se connecte depuis l'adresse sanctionnée, si elle n'est pas partagée. */
    private JdbcClient.StatementSpec concernant(UUID visiteurId, String sql) {
        return jdbc.sql(sql.formatted(CONCERNE)).param(VISITEUR, visiteurId).param(IP, ip(visiteurId), Types.VARCHAR);
    }

    private String ip(UUID visiteurId) {
        return adresses.empreintePropre(visiteurId).orElse(null);
    }

    private static OffsetDateTime date(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
