package sn.jokko.moderation.domain.command;

import java.util.UUID;

/** @param conserver faux pour lever le gel : la preuve suit alors la suppression automatique */
public record ReexaminerCommand(UUID preuveId, String note, boolean conserver) {
}
