package sn.jokko.moderation.domain.port.in;

import sn.jokko.moderation.domain.command.AnalyserImageCommand;
import sn.jokko.moderation.domain.model.VerdictImage;

public interface AnalyserImageUseCase {

    /**
     * Note l'image, puis l'oublie. Une nudité presque certaine vaut un signalement automatique, ou confirme celui que la
     * personne vient de faire pour nudité.
     */
    VerdictImage analyser(AnalyserImageCommand command);
}
