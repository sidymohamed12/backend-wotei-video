package sn.jokko.acces.infrastructure.persistence;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.time.Clock;
import java.time.Duration;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sn.jokko.acces.infrastructure.config.AccesProperties;
import sn.jokko.acces.infrastructure.security.SignatureServeur;
import sn.jokko.shared.domain.port.out.AdresseVisiteurPort;

@Repository
@RequiredArgsConstructor
public class JdbcAdresseVisiteur implements AdresseVisiteurPort {

    private static final String CONTEXTE = "adresse-ip:v1:";
    /** Une machine change souvent la seconde moitié de son IPv6. La première désigne sa connexion. */
    private static final int PREFIXE_IPV6 = 8;

    private static final Duration PERIODE_PARTAGE = Duration.ofDays(1);

    private final JdbcClient jdbc;
    private final SignatureServeur signature;
    private final AccesProperties properties;
    private final Clock clock;

    @Override
    public void retenir(UUID visiteurId, InetAddress adresse) {
        jdbc.sql("UPDATE visiteur SET ip_empreinte = :ip WHERE id = :id AND ip_empreinte IS DISTINCT FROM :ip")
                .param("ip", empreinte(adresse))
                .param("id", visiteurId)
                .update();
    }

    @Override
    public Optional<String> empreinteDe(UUID visiteurId) {
        return jdbc.sql("SELECT ip_empreinte FROM visiteur WHERE id = ? AND ip_empreinte IS NOT NULL")
                .param(visiteurId)
                .query(String.class)
                .optional();
    }

    /**
     * Seuls comptent les visiteurs qui ont rencontré quelqu'un : une personne bannie ne peut plus le faire, donc vider
     * ses cookies en boucle ne fait pas passer son adresse pour partagée.
     */
    @Override
    public Optional<String> empreintePropre(UUID visiteurId) {
        return jdbc.sql("""
                        SELECT v.ip_empreinte FROM visiteur v
                        WHERE v.id = :id AND v.ip_empreinte IS NOT NULL
                          AND (SELECT count(*) FROM (
                                  SELECT 1 FROM visiteur voisin
                                  WHERE voisin.ip_empreinte = v.ip_empreinte
                                    AND EXISTS (SELECT 1 FROM participant_rencontre p
                                                WHERE p.visiteur_id = voisin.id AND p.rejoint_le >= :depuis)
                                  LIMIT :seuil) voisins) < :seuil""")
                .param("id", visiteurId)
                .param("depuis", clock.instant().minus(PERIODE_PARTAGE).atOffset(ZoneOffset.UTC))
                .param("seuil", properties.visiteursAdressePartagee())
                .query(String.class)
                .optional();
    }

    private String empreinte(InetAddress adresse) {
        byte[] octets = adresse.getAddress();
        byte[] connexion = adresse instanceof Inet6Address ? Arrays.copyOf(octets, PREFIXE_IPV6) : octets;
        return signature.signer(CONTEXTE + HexFormat.of().formatHex(connexion));
    }
}
