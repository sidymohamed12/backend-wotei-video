package sn.jokko.administration.domain.port.out;

import sn.jokko.administration.domain.model.LigneJournal;
import sn.jokko.shared.domain.model.Tranche;

public interface JournalRepository {

    Tranche<LigneJournal> lister(int page);
}
