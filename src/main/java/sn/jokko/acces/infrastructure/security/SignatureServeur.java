package sn.jokko.acces.infrastructure.security;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.util.Base64;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sn.jokko.acces.infrastructure.config.AccesProperties;

/** Signature que personne ne peut refaire sans la clé du serveur. Chaque usage a son propre préfixe. */
@Component
@RequiredArgsConstructor
public class SignatureServeur {

    private static final String ALGORITHME = "HmacSHA256";

    private final AccesProperties properties;

    public String signer(String texte) {
        try {
            Mac mac = Mac.getInstance(ALGORITHME);
            mac.init(new SecretKeySpec(properties.cookieSecret().getBytes(StandardCharsets.UTF_8), ALGORITHME));
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(mac.doFinal(texte.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Signature impossible", exception);
        }
    }
}
