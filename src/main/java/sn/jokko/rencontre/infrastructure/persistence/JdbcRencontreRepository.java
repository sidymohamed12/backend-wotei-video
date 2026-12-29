package sn.jokko.rencontre.infrastructure.persistence;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import sn.jokko.rencontre.domain.model.Participation;
import sn.jokko.rencontre.domain.model.RaisonFin;
import sn.jokko.rencontre.domain.model.RencontreOuverte;
import sn.jokko.rencontre.domain.port.out.RencontreRepository;

/** SQL direct : deux insertions et une mise à jour conditionnelle, sans objet à charger. */
@Repository
@RequiredArgsConstructor
public class JdbcRencontreRepository implements RencontreRepository {

    private final JdbcClient jdbc;

    @Override
    @Transactional
    public void enregistrer(Participation initiateur, Instant demarreeLe) {
        OffsetDateTime debut = demarreeLe.atOffset(ZoneOffset.UTC);
        fermerRencontresOubliees(initiateur, debut);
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

    /**
     * L'état en direct dit que ces deux visiteurs sont libres. Une rencontre encore ouverte en base vient donc
     * d'un arrêt brutal : sans ce nettoyage, le visiteur ne pourrait plus jamais être apparié.
     */
    private void fermerRencontresOubliees(Participation participation, OffsetDateTime fin) {
        jdbc.sql("""
                        UPDATE rencontre SET terminee_le = ?, raison_fin = ?
                        WHERE terminee_le IS NULL AND id IN (
                            SELECT rencontre_id FROM participant_rencontre
                            WHERE visiteur_id IN (?, ?) AND quitte_le IS NULL)""")
                .params(fin, RaisonFin.ERREUR_SERVEUR.name(), participation.visiteurId(), participation.pairId())
                .update();
        jdbc.sql("""
                        UPDATE participant_rencontre SET quitte_le = ?
                        WHERE quitte_le IS NULL AND rencontre_id IN (
                            SELECT rencontre_id FROM participant_rencontre
                            WHERE visiteur_id IN (?, ?) AND quitte_le IS NULL)""")
                .params(fin, participation.visiteurId(), participation.pairId())
                .update();
    }

    private void ajouterParticipant(Participation participation, OffsetDateTime debut) {
        jdbc.sql("""
                        INSERT INTO participant_rencontre (rencontre_id, visiteur_id, role, rejoint_le)
                        VALUES (?, ?, ?, ?)""")
                .params(participation.rencontreId(), participation.visiteurId(), participation.role().name(), debut)
                .update();
    }

    @Override
    public List<RencontreOuverte> ouvertesAvant(Instant date) {
        return jdbc.sql("""
                        SELECT r.id, r.demarree_le,
                               array(SELECT p.visiteur_id FROM participant_rencontre p WHERE p.rencontre_id = r.id) AS participants
                        FROM rencontre r WHERE r.terminee_le IS NULL AND r.demarree_le < ?
                        ORDER BY r.demarree_le LIMIT 500""")
                .param(date.atOffset(ZoneOffset.UTC))
                .query((ligne, numero) -> new RencontreOuverte(
                        ligne.getObject("id", UUID.class),
                        ligne.getObject("demarree_le", OffsetDateTime.class).toInstant(),
                        List.of((UUID[]) ligne.getArray("participants").getArray())))
                .list();
    }

    @Override
    public void oublier(UUID visiteurId) {
        jdbc.sql("DELETE FROM participant_rencontre WHERE visiteur_id = ?").param(visiteurId).update();
    }
}
