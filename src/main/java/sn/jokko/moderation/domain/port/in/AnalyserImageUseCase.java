package sn.jokko.moderation.domain.port.in;

import sn.jokko.moderation.domain.command.AnalyserImageCommand;
import sn.jokko.moderation.domain.model.VerdictImage;

public interface AnalyserImageUseCase {

    /** Note l'image, puis l'oublie. Une nudité presque certaine vaut un signalement automatique. */
    VerdictImage analyser(AnalyserImageCommand command);
}
