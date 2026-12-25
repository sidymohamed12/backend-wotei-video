package sn.wotei.video.rencontre.infrastructure.persistence;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sn.wotei.video.rencontre.domain.port.out.BlocageRepository;

@Repository
@RequiredArgsConstructor
public class JdbcBlocageRepository implements BlocageRepository {

    private final JdbcClient jdbc;

    /** PostgreSQL ordonne lui-même le couple : Java ne compare pas les UUID de la même façon. */
    @Override
    public void bloquer(UUID visiteurA, UUID visiteurB, Instant date) {
        jdbc.sql("""
                        INSERT INTO blocage (visiteur_a, visiteur_b, cree_le)
                        VALUES (LEAST(:a, :b), GREATEST(:a, :b), :date)
                        ON CONFLICT DO NOTHING""")
                .param("a", visiteurA)
                .param("b", visiteurB)
                .param("date", date.atOffset(ZoneOffset.UTC))
                .update();
    }

    @Override
    public List<UUID> bloquesAvec(UUID visiteurId) {
        return jdbc.sql("""
                        SELECT visiteur_b FROM blocage WHERE visiteur_a = :id
                        UNION ALL
                        SELECT visiteur_a FROM blocage WHERE visiteur_b = :id""")
                .param("id", visiteurId)
                .query(UUID.class)
                .list();
    }
}
