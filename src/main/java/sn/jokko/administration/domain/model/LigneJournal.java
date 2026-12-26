package sn.jokko.administration.domain.model;

import java.time.Instant;
import java.util.UUID;

/** @param cibleId dossier concerné, ou null pour un réglage */
public record LigneJournal(long id, String action, UUID cibleId, Instant faitLe) {
}
