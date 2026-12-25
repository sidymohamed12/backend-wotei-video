package sn.wotei.video.administration.infrastructure.web.controller.implement;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import sn.wotei.video.administration.domain.port.in.ConnexionAdminUseCase;
import sn.wotei.video.administration.infrastructure.security.CookieAdmin;
import sn.wotei.video.administration.infrastructure.web.controller.ConnexionAdminController;
import sn.wotei.video.administration.infrastructure.web.dto.request.CodeRequest;
import sn.wotei.video.administration.infrastructure.web.dto.request.MotDePasseRequest;
import sn.wotei.video.administration.infrastructure.web.dto.response.DemandeResponse;

@RestController
@RequiredArgsConstructor
public class ConnexionAdminControllerImpl implements ConnexionAdminController {

    private final ConnexionAdminUseCase connexion;
    private final CookieAdmin cookie;

    @Override
    public ResponseEntity<DemandeResponse> demander(MotDePasseRequest demande) {
        return ResponseEntity.accepted().body(new DemandeResponse(connexion.demander(demande.motDePasse())));
    }

    @Override
    public ResponseEntity<Void> confirmer(CodeRequest demande) {
        return avecCookie(cookie.creer(connexion.confirmer(demande.demandeId(), demande.code())));
    }

    @Override
    public ResponseEntity<Void> fermer(HttpServletRequest requete) {
        cookie.lire(requete).ifPresent(connexion::fermer);
        return avecCookie(cookie.effacer());
    }

    private static ResponseEntity<Void> avecCookie(ResponseCookie valeur) {
        return ResponseEntity.noContent().header(HttpHeaders.SET_COOKIE, valeur.toString()).build();
    }
}
