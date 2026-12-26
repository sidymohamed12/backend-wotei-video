package sn.jokko.acces.application.usecase;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import sn.jokko.acces.domain.command.CreerInvitationCommand;
import sn.jokko.acces.domain.exception.InvitationImposeeException;
import sn.jokko.acces.domain.exception.InvitationInconnueException;
import sn.jokko.acces.domain.model.Invitation;
import sn.jokko.acces.domain.model.InvitationCreee;
import sn.jokko.acces.domain.model.ReglagesInvitation;
import sn.jokko.acces.domain.port.in.GererInvitationsUseCase;
import sn.jokko.acces.domain.port.out.InvitationRepository;
import sn.jokko.acces.domain.port.out.ReglesAccesPort;
import sn.jokko.shared.domain.port.out.JournalAdminPort;

@Service
@RequiredArgsConstructor
public class GererInvitationsUseCaseImpl implements GererInvitationsUseCase {

    /** Sans 0, O, 1, I ni L, faciles à confondre quand on recopie un code. */
    private static final String ALPHABET = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    private static final int LONGUEUR = 10;
    private static final String PREFIXE = "JOKKO-";

    private final InvitationRepository invitations;
    private final ReglesAccesPort regles;
    private final JournalAdminPort journal;
    private final Clock clock;
    private final SecureRandom hasard = new SecureRandom();

    @Override
    public ReglagesInvitation consulter() {
        return new ReglagesInvitation(regles.surInvitation(), regles.invitationImposee(), invitations.lister());
    }

    @Override
    @Transactional
    public InvitationCreee creer(CreerInvitationCommand command) {
        Instant date = clock.instant();
        String code = tirerCode();
        Invitation invitation = new Invitation(UUID.randomUUID(), command.note(), command.utilisationsMax(), 0,
                date, date.plus(command.validite()), null);
        invitations.creer(invitation, code);
        journal.journaliser("INVITATION_CREEE", invitation.id(), date);
        return new InvitationCreee(invitation.id(), code);
    }

    @Override
    @Transactional
    public void revoquer(UUID id) {
        Instant date = clock.instant();
        if (!invitations.revoquer(id, date)) {
            throw new InvitationInconnueException();
        }
        journal.journaliser("INVITATION_REVOQUEE", id, date);
    }

    @Override
    @Transactional
    public void reserver(boolean surInvitation) {
        if (!surInvitation && regles.invitationImposee()) {
            throw new InvitationImposeeException();
        }
        invitations.reserverSite(surInvitation);
        journal.journaliser(surInvitation ? "SITE_SUR_INVITATION" : "SITE_OUVERT_A_TOUS", null, clock.instant());
    }

    private String tirerCode() {
        return PREFIXE + hasard.ints(LONGUEUR, 0, ALPHABET.length())
                .mapToObj(ALPHABET::charAt)
                .map(String::valueOf)
                .collect(Collectors.joining());
    }
}
