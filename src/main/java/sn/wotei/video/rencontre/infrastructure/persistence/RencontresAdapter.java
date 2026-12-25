package sn.wotei.video.rencontre.infrastructure.persistence;

import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import sn.wotei.video.rencontre.domain.port.out.BlocageRepository;
import sn.wotei.video.rencontre.domain.port.out.ConversationPort;
import sn.wotei.video.shared.domain.model.ActiviteVisiteur;
import sn.wotei.video.shared.domain.model.RencontrePassee;
import sn.wotei.video.shared.domain.port.out.RencontresPort;

/** Ouvre les rencontres aux autres features. */
@Component
@RequiredArgsConstructor
public class RencontresAdapter implements RencontresPort {

    private final JdbcClient jdbc;
    private final ConversationPort conversations;
    private final BlocageRepository blocages;

    @Override
    public Optional<RencontrePassee> trouver(UUID rencontreId, UUID participantId) {
        return jdbc.sql("""
                        SELECT pair.visiteur_id, r.terminee_le
                        FROM rencontre r
                        JOIN participant_rencontre moi ON moi.rencontre_id = r.id AND moi.visiteur_id = :moi
                        JOIN participant_rencontre pair ON pair.rencontre_id = r.id AND pair.visiteur_id <> :moi
                        WHERE r.id = :rencontre""")
                .param("moi", participantId)
                .param("rencontre", rencontreId)
                .query((ligne, numero) -> new RencontrePassee(
                        rencontreId,
                        ligne.getObject("visiteur_id", UUID.class),
                        instant(ligne.getObject("terminee_le", OffsetDateTime.class)),
                        conversations.lire(rencontreId)))
                .optional();
    }

    @Override
    public ActiviteVisiteur activite(UUID visiteurId, Duration dureeLongue, Instant recenteDepuis) {
        return jdbc.sql("""
                        SELECT count(*) FILTER (WHERE extract(epoch FROM r.terminee_le - r.demarree_le) > :longue),
                               count(*) FILTER (WHERE p.rejoint_le >= :depuis)
                        FROM participant_rencontre p JOIN rencontre r ON r.id = p.rencontre_id
                        WHERE p.visiteur_id = :visiteur""")
                .param("longue", dureeLongue.toSeconds())
                .param("depuis", recenteDepuis.atOffset(ZoneOffset.UTC))
                .param("visiteur", visiteurId)
                .query((ligne, numero) -> new ActiviteVisiteur(ligne.getLong(1), ligne.getLong(2)))
                .single();
    }

    @Override
    public void bloquer(UUID visiteurA, UUID visiteurB, Instant date) {
        blocages.bloquer(visiteurA, visiteurB, date);
    }

    private static Instant instant(OffsetDateTime date) {
        return date == null ? null : date.toInstant();
    }
}
