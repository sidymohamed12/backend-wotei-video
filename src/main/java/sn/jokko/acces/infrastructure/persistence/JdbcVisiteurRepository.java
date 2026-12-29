package sn.jokko.acces.infrastructure.persistence;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sn.jokko.acces.domain.model.Visiteur;
import sn.jokko.acces.domain.port.out.VisiteurRepository;
import sn.jokko.shared.domain.port.out.PremiereVisitePort;

@Repository
@RequiredArgsConstructor
public class JdbcVisiteurRepository implements VisiteurRepository, PremiereVisitePort {

    private final JdbcClient jdbc;

    @Override
    public Optional<Visiteur> trouver(UUID visiteurId) {
        return jdbc.sql("SELECT id, pays, regles_version, regles_acceptees_le FROM visiteur WHERE id = ?")
                .param(visiteurId)
                .query((ligne, numero) -> new Visiteur(
                        ligne.getObject("id", UUID.class),
                        ligne.getString("pays"),
                        ligne.getString("regles_version"),
                        ligne.getObject("regles_acceptees_le", OffsetDateTime.class).toInstant()))
                .optional();
    }

    @Override
    public Optional<Instant> premiereVisite(UUID visiteurId) {
        return jdbc.sql("SELECT cree_le FROM visiteur WHERE id = ?")
                .param(visiteurId)
                .query(OffsetDateTime.class)
                .optional()
                .map(OffsetDateTime::toInstant);
    }

    @Override
    public void enregistrer(Visiteur visiteur) {
        OffsetDateTime date = visiteur.reglesAccepteesLe().atOffset(ZoneOffset.UTC);
        jdbc.sql("""
                        INSERT INTO visiteur (id, pays, regles_version, regles_acceptees_le, cree_le)
                        VALUES (?, ?, ?, ?, ?)
                        ON CONFLICT (id) DO UPDATE SET
                            pays = EXCLUDED.pays,
                            regles_version = EXCLUDED.regles_version,
                            regles_acceptees_le = EXCLUDED.regles_acceptees_le""")
                .params(visiteur.id(), visiteur.pays(), visiteur.reglesVersion(), date, date)
                .update();
    }

    @Override
    public void marquerVisite(UUID visiteurId, Instant date) {
        OffsetDateTime maintenant = date.atOffset(ZoneOffset.UTC);
        jdbc.sql("UPDATE visiteur SET vu_le = ? WHERE id = ? AND vu_le < ?")
                .params(maintenant, visiteurId, maintenant.minusDays(1))
                .update();
    }

    @Override
    public void supprimer(UUID visiteurId) {
        jdbc.sql("DELETE FROM visiteur WHERE id = ?").param(visiteurId).update();
    }
}
