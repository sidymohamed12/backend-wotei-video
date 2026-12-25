package sn.wotei.video.shared.infrastructure.retention;

import java.time.Clock;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Supprime par petits lots, pour ne jamais bloquer longtemps une table. Rejouable. */
@Slf4j
@Component
@RequiredArgsConstructor
public class SuppressionParLots {

    private static final int LOT = 1_000;

    private final JdbcClient jdbc;
    private final Clock clock;

    /**
     * @param sql requête DELETE constante, avec les paramètres {@code :limite} (date) et {@code :lot}
     */
    public int supprimer(String nom, String sql, Duration age) {
        OffsetDateTime limite = clock.instant().minus(age).atOffset(ZoneOffset.UTC);
        int total = 0;
        int lignes;
        do {
            lignes = jdbc.sql(sql).param("limite", limite).param("lot", LOT).update();
            total += lignes;
        } while (lignes == LOT);
        if (total > 0) {
            log.info("Purge {} : {} lignes supprimées", nom, total);
        }
        return total;
    }
}
