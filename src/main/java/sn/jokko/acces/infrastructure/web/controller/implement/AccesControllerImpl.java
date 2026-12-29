package sn.jokko.acces.infrastructure.web.controller.implement;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestController;
import sn.jokko.acces.domain.command.EntrerCommand;
import sn.jokko.acces.domain.command.EntrerCommand.Conditions;
import sn.jokko.acces.domain.model.Visiteur;
import sn.jokko.acces.domain.port.in.EffacerVisiteurUseCase;
import sn.jokko.acces.domain.port.in.EntrerUseCase;
import sn.jokko.acces.infrastructure.security.CookieVisiteur;
import sn.jokko.acces.infrastructure.web.controller.AccesController;
import sn.jokko.acces.infrastructure.web.dto.request.EntrerRequest;
import sn.jokko.acces.infrastructure.web.dto.response.AccesResponse;
import sn.jokko.acces.infrastructure.web.mapper.AccesResponseFactory;
import sn.jokko.shared.domain.port.out.LocalisationPort;

@RestController
@RequiredArgsConstructor
public class AccesControllerImpl implements AccesController {

    private final EntrerUseCase entrer;
    private final EffacerVisiteurUseCase effacer;
    private final CookieVisiteur cookie;
    private final AccesResponseFactory reponses;
    private final LocalisationPort localisation;

    @Override
    public ResponseEntity<AccesResponse> consulter(HttpServletRequest request) {
        ResponseEntity.BodyBuilder reponse = ResponseEntity.ok();
        // Le filtre a déjà vérifié le visiteur : un principal présent suffit.
        boolean pret = request.getUserPrincipal() != null;
        Optional<UUID> visiteurId = cookie.lire(request).filter(id -> pret);
        visiteurId.ifPresent(id -> reponse.header(HttpHeaders.SET_COOKIE, cookie.creer(id).toString()));
        return reponse.body(reponses.creer(pret, localisation.paysDe(request.getRemoteAddr())));
    }

    @Override
    public ResponseEntity<Void> entrer(HttpServletRequest request, EntrerRequest entree) {
        Visiteur visiteur = entrer.entrer(new EntrerCommand(
                cookie.lire(request).orElse(null),
                new Conditions(entree.reglesVersion(), entree.majeurDeclare()),
                localisation.paysDe(request.getRemoteAddr()),
                entree.jetonTurnstile(),
                entree.codeInvitation()));
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.creer(visiteur.id()).toString())
                .build();
    }

    /** Lu dans le cookie et non dans le principal : effacer n'oblige pas à accepter d'abord de nouvelles règles. */
    @Override
    public ResponseEntity<Void> effacer(HttpServletRequest request) {
        cookie.lire(request).ifPresent(effacer::effacer);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookie.effacer().toString())
                .build();
    }
}
