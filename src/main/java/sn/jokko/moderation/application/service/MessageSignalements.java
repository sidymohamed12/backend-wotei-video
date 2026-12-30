package sn.jokko.moderation.application.service;

import java.time.Clock;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sn.jokko.moderation.domain.model.ANotifier;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.model.SignalementRecu;

/** Texte envoyé à l'administrateur. Ni contenu du chat ni identifiant de visiteur : il passe par un service extérieur. */
@Component
@RequiredArgsConstructor
public class MessageSignalements {

    /** Telegram refuse un message de plus de 4096 caractères. */
    private static final int DETAILS_MAX = 20;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM 'à' HH:mm", Locale.FRENCH);

    private final Clock clock;

    public String rediger(ANotifier nouveautes) {
        List<String> lignes = new ArrayList<>();
        ajouterSignalements(lignes, nouveautes.signalements());
        if (!nouveautes.contestations().isEmpty()) {
            lignes.add("Contestations à traiter sur la page d'administration : " + nouveautes.contestations().size());
        }
        return String.join("\n", lignes);
    }

    private void ajouterSignalements(List<String> lignes, List<SignalementRecu> signalements) {
        if (signalements.isEmpty()) {
            return;
        }
        lignes.add("Nouveaux signalements : " + signalements.size());
        signalements.stream().limit(DETAILS_MAX).map(this::decrire).forEach(lignes::add);
        if (signalements.size() > DETAILS_MAX) {
            lignes.add("- et " + (signalements.size() - DETAILS_MAX) + " autres");
        }
    }

    private String decrire(SignalementRecu signalement) {
        StringBuilder ligne = new StringBuilder("- ").append(libelle(signalement.motif()));
        if (signalement.automatique()) {
            ligne.append(" (vue par l'analyse d'image)");
        }
        ligne.append(", le ").append(date(signalement.creeLe()))
                .append(". Personne signalée ").append(signalement.recus()).append(" fois");
        if (signalement.banniJusqua() != null) {
            ligne.append(", bannie jusqu'au ").append(date(signalement.banniJusqua()));
        }
        ligne.append('.');
        if (signalement.motif().grave()) {
            ligne.append(" À traiter sur la page d'administration.");
        }
        return ligne.toString();
    }

    private String date(Instant instant) {
        return DATE.format(instant.atZone(clock.getZone()));
    }

    private static String libelle(Motif motif) {
        return switch (motif) {
            case NUDITE -> "Nudité";
            case MINEUR -> "Semble mineur";
            case HARCELEMENT -> "Harcèlement";
            case HAINE -> "Haine";
            case SPAM -> "Spam";
            case CHANTAGE -> "Chantage";
            case AUTRE -> "Autre motif";
        };
    }
}
