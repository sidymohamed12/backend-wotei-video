package sn.wotei.video.acces.infrastructure.web.controller.implement;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import sn.wotei.video.acces.domain.command.EntrerCommand;
import sn.wotei.video.acces.domain.command.EntrerCommand.Conditions;
import sn.wotei.video.acces.domain.model.Visiteur;
import sn.wotei.video.acces.domain.port.in.EntrerUseCase;
import sn.wotei.video.acces.infrastructure.security.CookieVisiteur;
import sn.wotei.video.acces.infrastructure.web.controller.AccesController;
import sn.wotei.video.acces.infrastructure.web.dto.request.EntrerRequest;
import sn.wotei.video.acces.infrastructure.web.dto.response.AccesResponse;
import sn.wotei.video.acces.infrastructure.web.mapper.AccesResponseFactory;

@RestController
@RequiredArgsConstructor
public class AccesControllerImpl implements AccesController {

    private final EntrerUseCase entrer;
    private final CookieVisiteur cookie;
    private final AccesResponseFactory reponses;

    @Override
    public ResponseEntity<AccesResponse> consulter(HttpServletRequest request) {
        ResponseEntity.BodyBuilder reponse = ResponseEntity.ok();
        // Le filtre a déjà vérifié le visiteur : un principal présent suffit.
        boolean pret = request.getUserPrincipal() != null;
        Optional<UUID> visiteurId = cookie.lire(request).filter(id -> pret);
        visiteurId.ifPresent(id -> reponse.header(HttpHeaders.SET_COOKIE, cookie.creer(id).toString()));
        return reponse.body(reponses.creer(pret));
    }

    @Override
    public ResponseEntity<Void> entrer(HttpServletRequest request, EntrerRequest entree) {
        Visiteur visiteur = entrer.entrer(new EntrerCommand(
                cookie.lire(request).orElse(null),
                new Conditions(entree.reglesVersion(), entree.majeurDeclare()),
                entree.pays(),
                entree.jetonTurnstile(),
                entree.codeInvitation()));
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.creer(visiteur.id()).toString())
                .build();
    }
}
