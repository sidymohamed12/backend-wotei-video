package sn.jokko.moderation.application.usecase;

import java.time.Clock;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.jokko.moderation.domain.command.AnalyserImageCommand;
import sn.jokko.moderation.domain.command.SignalerCommand;
import sn.jokko.moderation.domain.exception.ImageInvalideException;
import sn.jokko.moderation.domain.exception.RencontreInconnueException;
import sn.jokko.moderation.domain.exception.SignalementTardifException;
import sn.jokko.moderation.domain.exception.TropDImagesException;
import sn.jokko.moderation.domain.model.VerdictImage;
import sn.jokko.moderation.domain.port.in.AnalyserImageUseCase;
import sn.jokko.moderation.domain.port.in.SignalerUseCase;
import sn.jokko.moderation.domain.port.out.ClassifieurImagePort;
import sn.jokko.moderation.domain.port.out.DebitImagesPort;
import sn.jokko.moderation.domain.service.PolitiqueSanction;
import sn.jokko.shared.domain.model.RencontrePassee;
import sn.jokko.shared.domain.port.out.RencontresPort;

/** Sans transaction : aucune connexion à la base n'est tenue pendant l'analyse. */
@Service
@RequiredArgsConstructor
public class AnalyserImageUseCaseImpl implements AnalyserImageUseCase {

    private final DebitImagesPort debit;
    private final RencontresPort rencontres;
    private final ClassifieurImagePort classifieur;
    private final SignalerUseCase signaler;
    private final PolitiqueSanction politique;
    private final Clock clock;

    @Override
    public VerdictImage analyser(AnalyserImageCommand command) {
        if (!debit.accepter(command.auteurId())) {
            throw new TropDImagesException();
        }
        if (!command.recevable()) {
            throw new ImageInvalideException();
        }
        verifierRencontre(command);
        double note = classifieur.noterNudite(command.jpeg());
        VerdictImage verdict = politique.juger(note);
        if (verdict == VerdictImage.NUDITE) {
            signaler.signaler(SignalerCommand.parImage(command.auteurId(), command.rencontreId(), note));
        }
        return verdict;
    }

    /** Une image prise juste avant « Suivant » reste acceptée, comme un signalement. */
    private void verifierRencontre(AnalyserImageCommand command) {
        RencontrePassee rencontre = rencontres.trouver(command.rencontreId(), command.auteurId())
                .orElseThrow(RencontreInconnueException::new);
        if (rencontre.termineeAvant(clock.instant().minus(politique.regles().delaiSignalement()))) {
            throw new SignalementTardifException();
        }
    }
}
