package sn.wotei.video.acces.infrastructure.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sn.wotei.video.acces.domain.port.out.ReglesAccesPort;

@Component
@RequiredArgsConstructor
public class ConfigurationReglesAcces implements ReglesAccesPort {

    private final AccesProperties properties;

    @Override
    public String versionEnVigueur() {
        return properties.reglesVersion();
    }

    @Override
    public boolean accepteInvitation(String code) {
        if (!properties.surInvitation()) {
            return true;
        }
        return code != null && properties.codesInvitation().stream().anyMatch(valable -> egaux(valable, code));
    }

    /** Comparaison en temps constant : la durée ne révèle rien du code attendu. */
    private static boolean egaux(String attendu, String recu) {
        return MessageDigest.isEqual(
                attendu.getBytes(StandardCharsets.UTF_8), recu.strip().getBytes(StandardCharsets.UTF_8));
    }
}
