package sn.jokko.shared.domain.port.out;

import java.time.Instant;
import java.util.UUID;

/** Trace de ce que l'administrateur lit et décide. Une ligne écrite n'est jamais modifiée. */
public interface JournalAdminPort {

    /** @param cibleId dossier concerné, ou null pour un réglage */
    void journaliser(String action, UUID cibleId, Instant date);
}
