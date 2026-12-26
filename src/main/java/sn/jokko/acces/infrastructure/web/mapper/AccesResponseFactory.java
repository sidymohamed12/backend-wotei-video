package sn.jokko.acces.infrastructure.web.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sn.jokko.acces.infrastructure.config.AccesProperties;
import sn.jokko.acces.infrastructure.turnstile.TurnstileProperties;
import sn.jokko.acces.infrastructure.web.dto.response.AccesResponse;

@Component
@RequiredArgsConstructor
public class AccesResponseFactory {

    private final AccesProperties acces;
    private final TurnstileProperties turnstile;

    public AccesResponse creer(boolean pret, String pays) {
        String cleSite = turnstile.configure() ? turnstile.cleSite() : "";
        return new AccesResponse(pret, acces.reglesVersion(), acces.surInvitation(), cleSite, pays);
    }
}
