package sn.wotei.video.administration.infrastructure.security;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;
import org.springframework.web.util.WebUtils;
import sn.wotei.video.administration.infrastructure.config.AdminProperties;

/** Envoyé seulement aux routes d'administration, et illisible en JavaScript. */
@Component
public class CookieAdmin {

    public static final String NOM = "admin";
    public static final String CHEMIN = "/api/v1/admin";

    private final Duration duree;
    private final boolean securise;

    public CookieAdmin(AdminProperties properties, @Value("${app.acces.cookie-securise}") boolean securise) {
        this.duree = properties.dureeSession();
        this.securise = securise;
    }

    public ResponseCookie creer(String jeton) {
        return cookie(jeton, duree);
    }

    public ResponseCookie effacer() {
        return cookie("", Duration.ZERO);
    }

    public Optional<String> lire(HttpServletRequest request) {
        return Optional.ofNullable(WebUtils.getCookie(request, NOM)).map(Cookie::getValue)
                .filter(valeur -> !valeur.isBlank());
    }

    private ResponseCookie cookie(String valeur, Duration age) {
        return ResponseCookie.from(NOM, valeur)
                .httpOnly(true).secure(securise).sameSite("Strict").path(CHEMIN).maxAge(age).build();
    }
}
