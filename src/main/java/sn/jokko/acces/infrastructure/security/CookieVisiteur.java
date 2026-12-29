package sn.jokko.acces.infrastructure.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;
import sn.jokko.acces.infrastructure.config.AccesProperties;

/** Cookie « identifiant.signature ». Sans la clé du serveur, personne ne peut fabriquer celui d'un autre. */
@Component
@RequiredArgsConstructor
public class CookieVisiteur {

    public static final String NOM = "visiteur";

    private static final String CONTEXTE = "visiteur:v1:";
    private static final int TAILLE_UUID = 36;

    private final AccesProperties properties;
    private final SignatureServeur signature;

    public ResponseCookie creer(UUID visiteurId) {
        return construire(visiteurId + "." + signer(visiteurId), properties.cookieDuree());
    }

    /** Remplace le cookie par un autre, déjà expiré. */
    public ResponseCookie effacer() {
        return construire("", Duration.ZERO);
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

    private ResponseCookie construire(String valeur, Duration duree) {
        return ResponseCookie.from(NOM, valeur)
                .httpOnly(true)
                .secure(properties.cookieSecurise())
                .sameSite("Strict")
                .path("/")
                .maxAge(duree)
                .build();
    }

    private String signer(UUID visiteurId) {
        return signature.signer(CONTEXTE + visiteurId);
    }
}
