package sn.wotei.video.administration.infrastructure.redis;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;
import sn.wotei.video.administration.domain.port.out.SessionsAdminPort;
import sn.wotei.video.administration.infrastructure.config.AdminProperties;

@Component
@RequiredArgsConstructor
public class RedisSessionsAdmin implements SessionsAdminPort {

    private static final String CODE = "wotei:admin:code:";
    private static final String ESSAIS = "wotei:admin:essais:";
    private static final String ENVOIS = "wotei:admin:envois";
    private static final String SESSION = "wotei:admin:session:";

    private final StringRedisTemplate redis;
    private final AdminProperties properties;

    @Override
    public boolean retenirCode(UUID demandeId, String code) {
        Long envoyes = redis.opsForValue().increment(ENVOIS);
        redis.expire(ENVOIS, Duration.ofHours(1));
        if (envoyes == null || envoyes > properties.codesParHeure()) {
            return false;
        }
        redis.opsForValue().set(CODE + demandeId, empreinte(demandeId + code), properties.dureeCode());
        return true;
    }

    @Override
    public boolean consommerCode(UUID demandeId, String code) {
        String cle = CODE + demandeId;
        String attendue = redis.opsForValue().get(cle);
        if (attendue == null) {
            return false;
        }
        Long essais = redis.opsForValue().increment(ESSAIS + demandeId);
        redis.expire(ESSAIS + demandeId, properties.dureeCode());
        if (essais == null || essais > properties.essaisCode()) {
            redis.delete(cle);
            return false;
        }
        boolean exact = MessageDigest.isEqual(octets(attendue), octets(empreinte(demandeId + code)));
        // La suppression ne réussit qu'une fois : deux confirmations simultanées n'ouvrent qu'une session.
        return exact && Boolean.TRUE.equals(redis.delete(cle));
    }

    @Override
    public void ouvrir(String jeton) {
        redis.opsForValue().set(SESSION + empreinte(jeton), "1", properties.dureeSession());
    }

    @Override
    public boolean estOuverte(String jeton) {
        return Boolean.TRUE.equals(redis.hasKey(SESSION + empreinte(jeton)));
    }

    @Override
    public void fermer(String jeton) {
        redis.delete(SESSION + empreinte(jeton));
    }

    private static String empreinte(String valeur) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(octets(valeur)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 absent", exception);
        }
    }

    private static byte[] octets(String valeur) {
        return valeur.getBytes(StandardCharsets.UTF_8);
    }
}
