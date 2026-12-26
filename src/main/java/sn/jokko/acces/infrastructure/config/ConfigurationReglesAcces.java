package sn.jokko.acces.infrastructure.config;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sn.jokko.acces.domain.port.out.InvitationRepository;
import sn.jokko.acces.domain.port.out.ReglesAccesPort;

@Component
@RequiredArgsConstructor
public class ConfigurationReglesAcces implements ReglesAccesPort {

    private final AccesProperties properties;
    private final InvitationRepository invitations;
    private final Clock clock;

    @Override
    public String versionEnVigueur() {
        return properties.reglesVersion();
    }

    @Override
    public boolean surInvitation() {
        return invitationImposee() || invitations.siteReserve();
    }

    @Override
    public boolean invitationImposee() {
        return properties.surInvitation();
    }

    @Override
    public boolean accepteInvitation(String code) {
        if (!surInvitation()) {
            return true;
        }
        return code != null && (codeDuServeur(code) || invitations.estUtilisable(code, clock.instant()));
    }

    /** Un code du serveur sert autant de fois que voulu. */
    @Override
    public boolean consommerInvitation(String code) {
        if (!surInvitation()) {
            return true;
        }
        return code != null && (codeDuServeur(code) || invitations.consommer(code, clock.instant()));
    }

    private boolean codeDuServeur(String code) {
        return properties.codesInvitation().stream().anyMatch(valable -> egaux(valable, code));
    }

    /** Comparaison en temps constant : la durée ne révèle rien du code attendu. */
    private static boolean egaux(String attendu, String recu) {
        return MessageDigest.isEqual(
                attendu.getBytes(StandardCharsets.UTF_8), recu.strip().getBytes(StandardCharsets.UTF_8));
    }
}
