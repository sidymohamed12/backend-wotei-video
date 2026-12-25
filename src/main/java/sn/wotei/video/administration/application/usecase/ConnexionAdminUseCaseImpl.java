package sn.wotei.video.administration.application.usecase;

import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.wotei.video.administration.domain.exception.ConnexionRefuseeException;
import sn.wotei.video.administration.domain.port.in.ConnexionAdminUseCase;
import sn.wotei.video.administration.domain.port.out.MotDePasseAdminPort;
import sn.wotei.video.administration.domain.port.out.SessionsAdminPort;
import sn.wotei.video.shared.domain.port.out.MessageAdminPort;

@Service
@RequiredArgsConstructor
public class ConnexionAdminUseCaseImpl implements ConnexionAdminUseCase {

    private static final int CODES_POSSIBLES = 1_000_000;
    private static final int OCTETS_JETON = 32;

    private final MotDePasseAdminPort motDePasse;
    private final SessionsAdminPort sessions;
    private final MessageAdminPort messages;
    private final SecureRandom hasard = new SecureRandom();

    @Override
    public UUID demander(String saisi) {
        if (!motDePasse.estCorrect(saisi)) {
            throw new ConnexionRefuseeException();
        }
        UUID demandeId = UUID.randomUUID();
        String code = "%06d".formatted(hasard.nextInt(CODES_POSSIBLES));
        if (!sessions.retenirCode(demandeId, code)) {
            throw new ConnexionRefuseeException();
        }
        messages.envoyer("Code de connexion : " + code
                + ". Si ce n'est pas vous, changez le mot de passe administrateur.");
        return demandeId;
    }

    @Override
    public String confirmer(UUID demandeId, String code) {
        if (!sessions.consommerCode(demandeId, code)) {
            throw new ConnexionRefuseeException();
        }
        byte[] octets = new byte[OCTETS_JETON];
        hasard.nextBytes(octets);
        String jeton = HexFormat.of().formatHex(octets);
        sessions.ouvrir(jeton);
        return jeton;
    }

    @Override
    public boolean estOuverte(String jeton) {
        return sessions.estOuverte(jeton);
    }

    @Override
    public void fermer(String jeton) {
        sessions.fermer(jeton);
    }
}
