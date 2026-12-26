package sn.jokko.acces.domain.model;

import java.util.UUID;

/** @param code à transmettre : il ne pourra plus être relu */
public record InvitationCreee(UUID id, String code) {
}
