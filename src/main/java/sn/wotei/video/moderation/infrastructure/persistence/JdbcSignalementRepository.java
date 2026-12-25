package sn.wotei.video.moderation.infrastructure.persistence;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import sn.wotei.video.moderation.domain.model.Motif;
import sn.wotei.video.moderation.domain.model.Signalement;
import sn.wotei.video.moderation.domain.port.out.SignalementRepository;
import sn.wotei.video.shared.domain.model.MessageChat;

@Repository
@RequiredArgsConstructor
public class JdbcSignalementRepository implements SignalementRepository {

    private final JdbcClient jdbc;

    @Override
    public Optional<Signalement> trouver(UUID rencontreId, UUID auteurId) {
        return jdbc.sql("""
                        SELECT id, rencontre_id, auteur_id, cible_id, motif, auteur_fiable, cree_le
                        FROM signalement WHERE rencontre_id = ? AND auteur_id = ?""")
                .params(rencontreId, auteurId)
                .query((ligne, numero) -> new Signalement(
                        ligne.getObject("id", UUID.class),
                        ligne.getObject("rencontre_id", UUID.class),
                        ligne.getObject("auteur_id", UUID.class),
                        ligne.getObject("cible_id", UUID.class),
                        Motif.valueOf(ligne.getString("motif")),
                        ligne.getBoolean("auteur_fiable"),
                        ligne.getObject("cree_le", OffsetDateTime.class).toInstant()))
                .optional();
    }

    @Override
    @Transactional
    public boolean enregistrer(Signalement signalement, List<MessageChat> messages) {
        int lignes = jdbc.sql("""
                        INSERT INTO signalement
                            (id, rencontre_id, auteur_id, cible_id, motif, auteur_fiable, gel, cree_le)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                        ON CONFLICT (rencontre_id, auteur_id) DO NOTHING""")
                .params(signalement.id(), signalement.rencontreId(), signalement.auteurId(), signalement.cibleId(),
                        signalement.motif().name(), signalement.auteurFiable(), signalement.motif().grave(),
                        date(signalement.creeLe()))
                .update();
        if (lignes == 0) {
            return false;
        }
        for (int rang = 0; rang < messages.size(); rang++) {
            ajouterMessage(signalement.id(), rang, messages.get(rang));
        }
        return true;
    }

    @Override
    public long compterDe(UUID auteurId, Instant depuis) {
        return jdbc.sql("SELECT count(*) FROM signalement WHERE auteur_id = ? AND cree_le >= ?")
                .params(auteurId, date(depuis))
                .query(Long.class)
                .single();
    }

    @Override
    public long compterRapporteursFiables(UUID cibleId, Instant apres) {
        return jdbc.sql("""
                        SELECT count(DISTINCT auteur_id) FROM signalement
                        WHERE cible_id = ? AND cree_le > ? AND auteur_fiable""")
                .params(cibleId, date(apres))
                .query(Long.class)
                .single();
    }

    private void ajouterMessage(UUID signalementId, int rang, MessageChat message) {
        jdbc.sql("""
                        INSERT INTO message_signale (signalement_id, rang, auteur_id, texte, envoye_le)
                        VALUES (?, ?, ?, ?, ?)""")
                .params(signalementId, rang, message.auteurId(), message.texte(), date(message.envoyeLe()))
                .update();
    }

    private static OffsetDateTime date(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
