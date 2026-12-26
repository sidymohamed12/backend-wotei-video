package sn.jokko.acces.infrastructure.persistence;

import java.net.Inet6Address;
import java.net.InetAddress;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import sn.jokko.acces.infrastructure.security.SignatureServeur;
import sn.jokko.shared.domain.port.out.AdresseVisiteurPort;

@Repository
@RequiredArgsConstructor
public class JdbcAdresseVisiteur implements AdresseVisiteurPort {

    private static final String CONTEXTE = "adresse-ip:v1:";
    /** Une machine change souvent la seconde moitié de son IPv6. La première désigne sa connexion. */
    private static final int PREFIXE_IPV6 = 8;

    private final JdbcClient jdbc;
    private final SignatureServeur signature;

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

    private String empreinte(InetAddress adresse) {
        byte[] octets = adresse.getAddress();
        byte[] connexion = adresse instanceof Inet6Address ? Arrays.copyOf(octets, PREFIXE_IPV6) : octets;
        return signature.signer(CONTEXTE + HexFormat.of().formatHex(connexion));
    }
}
