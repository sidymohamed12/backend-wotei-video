package sn.wotei.video.rencontre.infrastructure.persistence;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import sn.wotei.video.rencontre.domain.model.Participation;
import sn.wotei.video.rencontre.domain.model.RaisonFin;
import sn.wotei.video.rencontre.domain.port.out.PaysOuvertPort;
import sn.wotei.video.rencontre.domain.port.out.RencontreRepository;

/** SQL direct : deux insertions et une mise à jour conditionnelle, sans objet à charger. */
@Repository
@RequiredArgsConstructor
public class JdbcRencontreRepository implements RencontreRepository, PaysOuvertPort {

    private final JdbcClient jdbc;

    @Override
    @Transactional
    public void enregistrer(Participation initiateur, Instant demarreeLe) {
        OffsetDateTime debut = demarreeLe.atOffset(ZoneOffset.UTC);
        jdbc.sql("INSERT INTO rencontre (id, pays, demarree_le) VALUES (?, ?, ?)")
                .params(initiateur.rencontreId(), initiateur.pays(), debut)
                .update();
        ajouterParticipant(initiateur, debut);
        ajouterParticipant(initiateur.vueDuPair(), debut);
    }

    @Override
    @Transactional
    public boolean terminer(UUID rencontreId, RaisonFin raison, Instant termineeLe) {
        OffsetDateTime fin = termineeLe.atOffset(ZoneOffset.UTC);
        int lignes = jdbc.sql("""
                        UPDATE rencontre SET terminee_le = ?, raison_fin = ?
                        WHERE id = ? AND terminee_le IS NULL""")
                .params(fin, raison.name(), rencontreId)
                .update();
        if (lignes == 0) {
            return false;
        }
        jdbc.sql("UPDATE participant_rencontre SET quitte_le = ? WHERE rencontre_id = ?")
                .params(fin, rencontreId)
                .update();
        return true;
    }

    @Override
    public boolean estOuvert(String pays) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM politique_pays WHERE code = ? AND actif)")
                .param(pays)
                .query(Boolean.class)
                .single();
    }

    private void ajouterParticipant(Participation participation, OffsetDateTime debut) {
        jdbc.sql("""
                        INSERT INTO participant_rencontre (rencontre_id, visiteur_id, role, rejoint_le)
                        VALUES (?, ?, ?, ?)""")
                .params(participation.rencontreId(), participation.visiteurId(), participation.role().name(), debut)
                .update();
    }
}
