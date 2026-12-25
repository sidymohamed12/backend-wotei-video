package sn.wotei.video.acces.infrastructure.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;
import sn.wotei.video.acces.infrastructure.config.AccesProperties;

/** Cookie « identifiant.signature ». Sans la clé du serveur, personne ne peut fabriquer celui d'un autre. */
@Component
@RequiredArgsConstructor
public class CookieVisiteur {

    public static final String NOM = "visiteur";

    private static final String ALGORITHME = "HmacSHA256";
    private static final String CONTEXTE = "visiteur:v1:";
    private static final int TAILLE_UUID = 36;

    private final AccesProperties properties;

    public ResponseCookie creer(UUID visiteurId) {
        return ResponseCookie.from(NOM, visiteurId + "." + signer(visiteurId))
                .httpOnly(true)
                .secure(properties.cookieSecurise())
                .sameSite("Strict")
                .path("/")
                .maxAge(properties.cookieDuree())
                .build();
    }

    /** L'identifiant, seulement si la signature est exacte. */
    public Optional<UUID> lire(HttpServletRequest request) {
        return Optional.ofNullable(WebUtils.getCookie(request, NOM)).map(Cookie::getValue).flatMap(this::verifier);
    }

    private Optional<UUID> verifier(String valeur) {
        if (valeur.length() <= TAILLE_UUID || valeur.charAt(TAILLE_UUID) != '.') {
            return Optional.empty();
        }
        try {
            UUID visiteurId = UUID.fromString(valeur.substring(0, TAILLE_UUID));
            byte[] recue = valeur.substring(TAILLE_UUID + 1).getBytes(StandardCharsets.UTF_8);
            byte[] attendue = signer(visiteurId).getBytes(StandardCharsets.UTF_8);
            return MessageDigest.isEqual(attendue, recue) ? Optional.of(visiteurId) : Optional.empty();
        } catch (IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    private String signer(UUID visiteurId) {
        try {
            Mac mac = Mac.getInstance(ALGORITHME);
            mac.init(new SecretKeySpec(properties.cookieSecret().getBytes(StandardCharsets.UTF_8), ALGORITHME));
            byte[] signature = mac.doFinal((CONTEXTE + visiteurId).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(signature);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException("Signature impossible", exception);
        }
    }
}
