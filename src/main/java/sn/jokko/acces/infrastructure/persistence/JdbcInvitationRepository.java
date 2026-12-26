package sn.jokko.acces.infrastructure.persistence;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sn.jokko.acces.domain.model.Invitation;
import sn.jokko.acces.domain.port.out.InvitationRepository;
import sn.jokko.acces.infrastructure.security.SignatureServeur;

/** Seule l'empreinte d'un code est gardée. Changer la clé du serveur rend donc tous les codes inutilisables. */
@Repository
@RequiredArgsConstructor
public class JdbcInvitationRepository implements InvitationRepository {

    private static final String CONTEXTE = "invitation:v1:";
    private static final String EMPREINTE = "empreinte";
    private static final String DATE = "date";
    private static final String UTILISABLE = """
            empreinte = :empreinte AND revoquee_le IS NULL AND expire_le > :date AND utilisations < utilisations_max""";

    private final JdbcClient jdbc;
    private final SignatureServeur signature;

    @Override
    public List<Invitation> lister() {
        return jdbc.sql("""
                        SELECT id, note, utilisations_max, utilisations, cree_le, expire_le, revoquee_le
                        FROM invitation ORDER BY cree_le DESC LIMIT 100""")
                .query((ligne, numero) -> new Invitation(
                        ligne.getObject("id", UUID.class),
                        ligne.getString("note"),
                        ligne.getInt("utilisations_max"),
                        ligne.getInt("utilisations"),
                        instant(ligne, "cree_le"),
                        instant(ligne, "expire_le"),
                        instant(ligne, "revoquee_le")))
                .list();
    }

    @Override
    public void creer(Invitation invitation, String code) {
        jdbc.sql("""
                        INSERT INTO invitation (id, empreinte, note, utilisations_max, cree_le, expire_le)
                        VALUES (?, ?, ?, ?, ?, ?)""")
                .params(invitation.id(), empreinte(code), invitation.note(), invitation.utilisationsMax(),
                        date(invitation.creeLe()), date(invitation.expireLe()))
                .update();
    }

    @Override
    public boolean revoquer(UUID id, Instant date) {
        return jdbc.sql("UPDATE invitation SET revoquee_le = COALESCE(revoquee_le, ?) WHERE id = ?")
                .params(date(date), id).update() == 1;
    }

    @Override
    public boolean estUtilisable(String code, Instant date) {
        return jdbc.sql("SELECT EXISTS (SELECT 1 FROM invitation WHERE " + UTILISABLE + ")")
                .param(EMPREINTE, empreinte(code)).param(DATE, date(date))
                .query(Boolean.class).single();
    }

    @Override
    public boolean consommer(String code, Instant date) {
        return jdbc.sql("UPDATE invitation SET utilisations = utilisations + 1 WHERE " + UTILISABLE)
                .param(EMPREINTE, empreinte(code)).param(DATE, date(date))
                .update() == 1;
    }

    @Override
    public boolean siteReserve() {
        return jdbc.sql("SELECT sur_invitation FROM reglage_acces").query(Boolean.class).single();
    }

    @Override
    public void reserverSite(boolean surInvitation) {
        jdbc.sql("UPDATE reglage_acces SET sur_invitation = ?").param(surInvitation).update();
    }

    /** Un code recopié en minuscules ou avec un espace autour reste valable. */
    private String empreinte(String code) {
        return signature.signer(CONTEXTE + code.strip().toUpperCase(Locale.ROOT));
    }

    private static Instant instant(ResultSet ligne, String colonne) throws SQLException {
        OffsetDateTime date = ligne.getObject(colonne, OffsetDateTime.class);
        return date == null ? null : date.toInstant();
    }

    private static OffsetDateTime date(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
