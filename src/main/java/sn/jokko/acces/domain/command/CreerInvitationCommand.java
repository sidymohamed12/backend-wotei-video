package sn.jokko.acces.domain.command;

import java.time.Duration;

public record CreerInvitationCommand(String note, int utilisationsMax, Duration validite) {
}
