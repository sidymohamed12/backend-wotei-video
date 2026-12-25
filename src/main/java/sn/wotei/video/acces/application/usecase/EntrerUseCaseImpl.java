package sn.wotei.video.acces.application.usecase;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.wotei.video.acces.domain.command.EntrerCommand;
import sn.wotei.video.acces.domain.command.EntrerCommand.Conditions;
import sn.wotei.video.acces.domain.exception.InvitationInvalideException;
import sn.wotei.video.acces.domain.exception.MajoriteRequiseException;
import sn.wotei.video.acces.domain.exception.ReglesPerimeesException;
import sn.wotei.video.acces.domain.exception.VerificationRefuseeException;
import sn.wotei.video.acces.domain.model.Visiteur;
import sn.wotei.video.acces.domain.port.in.EntrerUseCase;
import sn.wotei.video.acces.domain.port.out.AntiRobotPort;
import sn.wotei.video.acces.domain.port.out.ReglesAccesPort;
import sn.wotei.video.acces.domain.port.out.VisiteurRepository;
import sn.wotei.video.shared.domain.exception.PaysFermeException;
import sn.wotei.video.shared.domain.port.out.PaysOuvertPort;

@Service
@RequiredArgsConstructor
public class EntrerUseCaseImpl implements EntrerUseCase {

    private final VisiteurRepository visiteurs;
    private final ReglesAccesPort regles;
    private final PaysOuvertPort paysOuverts;
    private final AntiRobotPort antiRobot;
    private final Clock clock;

    @Override
    public Visiteur entrer(EntrerCommand command) {
        verifierConditions(command.conditions());
        if (!paysOuverts.estOuvert(command.pays())) {
            throw new PaysFermeException();
        }
        UUID visiteurId = connu(command).map(Visiteur::id).orElseGet(() -> accueillir(command));
        Visiteur visiteur = new Visiteur(
                visiteurId, command.pays(), command.conditions().reglesVersion(), clock.instant());
        visiteurs.enregistrer(visiteur);
        return visiteur;
    }

    private void verifierConditions(Conditions conditions) {
        if (!conditions.majeurDeclare()) {
            throw new MajoriteRequiseException();
        }
        if (!regles.versionEnVigueur().equals(conditions.reglesVersion())) {
            throw new ReglesPerimeesException();
        }
    }

    private Optional<Visiteur> connu(EntrerCommand command) {
        return Optional.ofNullable(command.visiteurConnu()).flatMap(visiteurs::trouver);
    }

    /** Contrôles réservés aux nouveaux. L'anti-robot vient en dernier : son jeton ne sert qu'une fois. */
    private UUID accueillir(EntrerCommand command) {
        if (!regles.accepteInvitation(command.codeInvitation())) {
            throw new InvitationInvalideException();
        }
        if (!antiRobot.estHumain(command.jetonAntiRobot())) {
            throw new VerificationRefuseeException();
        }
        return UUID.randomUUID();
    }
}
