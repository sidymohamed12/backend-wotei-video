package sn.jokko.acces.infrastructure.web.mapper;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sn.jokko.acces.domain.port.out.ReglesAccesPort;
import sn.jokko.acces.infrastructure.turnstile.TurnstileProperties;
import sn.jokko.acces.infrastructure.web.dto.response.AccesResponse;

@Component
@RequiredArgsConstructor
public class AccesResponseFactory {

    private final ReglesAccesPort regles;
    private final TurnstileProperties turnstile;

    public AccesResponse creer(boolean pret, String pays) {
        String cleSite = turnstile.configure() ? turnstile.cleSite() : "";
        return new AccesResponse(pret, regles.versionEnVigueur(), regles.surInvitation(), cleSite, pays);
    }
}
