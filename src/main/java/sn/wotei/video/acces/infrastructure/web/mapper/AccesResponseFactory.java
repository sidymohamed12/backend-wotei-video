package sn.wotei.video.acces.infrastructure.web.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sn.wotei.video.acces.infrastructure.config.AccesProperties;
import sn.wotei.video.acces.infrastructure.turnstile.TurnstileProperties;
import sn.wotei.video.acces.infrastructure.web.dto.response.AccesResponse;

@Component
@RequiredArgsConstructor
public class AccesResponseFactory {

    private final AccesProperties acces;
    private final TurnstileProperties turnstile;

    public AccesResponse creer(boolean pret) {
        String cleSite = turnstile.configure() ? turnstile.cleSite() : "";
        return new AccesResponse(pret, acces.reglesVersion(), acces.surInvitation(), cleSite);
    }
}
