package sn.jokko.administration.infrastructure.persistence;

import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sn.jokko.administration.domain.model.LigneJournal;
import sn.jokko.administration.domain.port.out.JournalRepository;
import sn.jokko.shared.domain.model.Tranche;
import sn.jokko.shared.domain.port.out.JournalAdminPort;

@Repository
@RequiredArgsConstructor
public class JdbcJournalRepository implements JournalRepository, JournalAdminPort {

    private final JdbcClient jdbc;

    @Override
    public void journaliser(String action, UUID cibleId, Instant date) {
        jdbc.sql("INSERT INTO journal_admin (action, cible_id, fait_le) VALUES (:action, :cible, :date)")
                .param("action", action)
                .param("cible", cibleId, Types.OTHER)
                .param("date", date.atOffset(ZoneOffset.UTC))
                .update();
    }

    @Override
    public Tranche<LigneJournal> lister(int page) {
        List<LigneJournal> lignes = jdbc.sql("""
                        SELECT id, action, cible_id, fait_le FROM journal_admin ORDER BY id DESC LIMIT ? OFFSET ?""")
                .params(Tranche.TAILLE, Tranche.decalage(page))
                .query((ligne, numero) -> new LigneJournal(
                        ligne.getLong("id"),
                        ligne.getString("action"),
                        ligne.getObject("cible_id", UUID.class),
                        ligne.getObject("fait_le", OffsetDateTime.class).toInstant()))
                .list();
        long total = jdbc.sql("SELECT count(*) FROM journal_admin").query(Long.class).single();
        return new Tranche<>(lignes, page, total);
    }
}
