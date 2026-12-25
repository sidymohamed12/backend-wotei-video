package sn.wotei.video.moderation.application.usecase;

import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import sn.wotei.video.moderation.domain.model.ANotifier;
import sn.wotei.video.moderation.domain.model.Motif;
import sn.wotei.video.moderation.domain.port.in.NotifierAdminUseCase;
import sn.wotei.video.moderation.domain.port.out.DecisionRepository;
import sn.wotei.video.moderation.domain.port.out.DossierRepository;
import sn.wotei.video.shared.domain.port.out.MessageAdminPort;

@Service
@RequiredArgsConstructor
public class NotifierAdminUseCaseImpl implements NotifierAdminUseCase {

    private final DossierRepository dossiers;
    private final DecisionRepository decisions;
    private final MessageAdminPort messages;
    private final Clock clock;

    /** Marqué après l'envoi : au pire un doublon, jamais une alerte perdue. */
    @Override
    public void notifier() {
        ANotifier nouveautes = dossiers.aNotifier();
        if (nouveautes.vide()) {
            return;
        }
        messages.envoyer(texte(nouveautes));
        decisions.marquerNotifies(nouveautes, clock.instant());
    }

    private static String texte(ANotifier nouveautes) {
        List<String> lignes = new ArrayList<>();
        lignes.add("À traiter sur la page d'administration :");
        ajouter(lignes, "Alerte « semble mineur »", nouveautes.nombre(Motif.MINEUR));
        ajouter(lignes, "Alerte « chantage »", nouveautes.nombre(Motif.CHANTAGE));
        ajouter(lignes, "Contestation", nouveautes.contestations().size());
        return String.join("\n", lignes);
    }

    private static void ajouter(List<String> lignes, String libelle, long nombre) {
        if (nombre > 0) {
            lignes.add("- " + libelle + " : " + nombre);
        }
    }
}
