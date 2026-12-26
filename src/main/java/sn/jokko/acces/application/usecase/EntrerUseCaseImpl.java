package sn.jokko.acces.application.usecase;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.jokko.acces.domain.command.EntrerCommand;
import sn.jokko.acces.domain.command.EntrerCommand.Conditions;
import sn.jokko.acces.domain.exception.InvitationInvalideException;
import sn.jokko.acces.domain.exception.MajoriteRequiseException;
import sn.jokko.acces.domain.exception.ReglesPerimeesException;
import sn.jokko.acces.domain.exception.VerificationRefuseeException;
import sn.jokko.acces.domain.model.Visiteur;
import sn.jokko.acces.domain.port.in.EntrerUseCase;
import sn.jokko.acces.domain.port.out.AntiRobotPort;
import sn.jokko.acces.domain.port.out.ReglesAccesPort;
import sn.jokko.acces.domain.port.out.VisiteurRepository;
import sn.jokko.shared.domain.exception.PaysFermeException;
import sn.jokko.shared.domain.port.out.PaysOuvertPort;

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

    /** Contrôles réservés aux nouveaux. L'anti-robot vient après l'invitation : son jeton ne sert qu'une fois. */
    private UUID accueillir(EntrerCommand command) {
        if (!regles.accepteInvitation(command.codeInvitation())) {
            throw new InvitationInvalideException();
        }
        if (!antiRobot.estHumain(command.jetonAntiRobot())) {
            throw new VerificationRefuseeException();
        }
        // Comptée seulement ici : une vérification ratée ne doit pas user l'invitation.
        if (!regles.consommerInvitation(command.codeInvitation())) {
            throw new InvitationInvalideException();
        }
        return UUID.randomUUID();
    }
}
