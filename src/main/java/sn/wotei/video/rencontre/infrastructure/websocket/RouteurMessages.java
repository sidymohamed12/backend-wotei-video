package sn.wotei.video.rencontre.infrastructure.websocket;

import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import sn.wotei.video.rencontre.domain.model.AccesIce;
import sn.wotei.video.rencontre.domain.model.MessageRelaye;
import sn.wotei.video.rencontre.domain.model.RaisonFin;
import sn.wotei.video.rencontre.domain.port.in.ConverserUseCase;
import sn.wotei.video.rencontre.domain.port.in.MaintenirPresenceUseCase;
import sn.wotei.video.rencontre.domain.port.in.ObtenirAccesIceUseCase;
import sn.wotei.video.rencontre.domain.port.in.QuitterUseCase;
import sn.wotei.video.rencontre.domain.port.in.RejoindreFileUseCase;
import sn.wotei.video.rencontre.domain.port.in.ReprendreUseCase;
import sn.wotei.video.rencontre.domain.port.in.TerminerRencontreUseCase;
import sn.wotei.video.rencontre.domain.port.in.TrouverPairUseCase;
import tools.jackson.databind.JsonNode;

/** Traduit chaque message reçu en un appel de use case. */
@Component
@RequiredArgsConstructor
public class RouteurMessages {

    private static final String SDP = "sdp";
    private static final String CANDIDAT = "candidate";
    private static final String TEXTE = "texte";
    private static final int SDP_MAX = 16_384;
    private static final int CANDIDAT_MAX = 2_048;
    private static final int CHAT_MAX = 500;

    private final RejoindreFileUseCase rejoindreFile;
    private final TerminerRencontreUseCase terminerRencontre;
    private final Presence presence;
    private final Echanges echanges;
    private final ConnexionsVisiteurs connexions;

    public void traiter(UUID visiteurId, MessageClient message) {
        switch (message.type()) {
            case "ping" -> repondreAuPing(visiteurId);
            case "file.rejoindre" -> rejoindre(visiteurId, message);
            case "file.quitter" -> presence.quitter().quitterFile(visiteurId);
            case "session.reprendre" -> presence.reprendre().reprendre(visiteurId, rencontreObligatoire(message));
            case "session.suivant" -> terminer(visiteurId, message, RaisonFin.SUIVANT);
            case "session.arreter" -> terminer(visiteurId, message, RaisonFin.ARRET);
            case "session.echec" -> terminer(visiteurId, message, RaisonFin.ECHEC_MEDIA);
            case "rtc.serveurs-ice" -> envoyerServeursIce(visiteurId, message);
            case "rtc.offre", "rtc.reponse" -> relayer(visiteurId, message,
                    Map.of(SDP, texteObligatoire(message, SDP, SDP_MAX)));
            case "rtc.ice" -> relayer(visiteurId, message, Map.of(CANDIDAT, candidat(message)));
            case "chat.message" -> converser(visiteurId, message);
            default -> throw new MessageInvalideException();
        }
    }

    /** Départ voulu : la rencontre se termine tout de suite. */
    public void deconnecter(UUID visiteurId) {
        presence.quitter().deconnecter(visiteurId);
    }

    /** Coupure : la rencontre attend le retour du visiteur. */
    public void suspendre(UUID visiteurId) {
        presence.reprendre().suspendre(visiteurId);
    }

    private void rejoindre(UUID visiteurId, MessageClient message) {
        presence.reprendre().renoncer(visiteurId);
        rejoindreFile.rejoindre(visiteurId, message.texte("pays"));
    }

    private void repondreAuPing(UUID visiteurId) {
        connexions.envoyer(visiteurId, MessageServeur.de("pong", null, Map.of()));
        presence.maintenir().maintenir(visiteurId);
    }

    private void terminer(UUID visiteurId, MessageClient message, RaisonFin raison) {
        terminerRencontre.terminer(visiteurId, rencontreObligatoire(message), raison);
    }

    private void envoyerServeursIce(UUID visiteurId, MessageClient message) {
        UUID rencontreId = rencontreObligatoire(message);
        AccesIce acces = echanges.accesIce().obtenir(visiteurId, rencontreId);
        connexions.envoyer(visiteurId, MessageServeur.de(message.type(), rencontreId, Map.of(
                "iceServers", acces.serveurs(),
                "iceTransportPolicy", acces.relaisForce() ? "relay" : "all")));
    }

    private void converser(UUID visiteurId, MessageClient message) {
        UUID rencontreId = rencontreObligatoire(message);
        MessageRelaye relaye = echanges.converser()
                .envoyer(visiteurId, rencontreId, texteObligatoire(message, TEXTE, CHAT_MAX));
        connexions.envoyer(relaye.pairId(),
                MessageServeur.de(message.type(), rencontreId, Map.of(TEXTE, relaye.texte())));
    }

    /** Seules les données validées passent, jamais le message d'origine. */
    private void relayer(UUID visiteurId, MessageClient message, Map<String, Object> data) {
        UUID rencontreId = rencontreObligatoire(message);
        UUID pairId = echanges.pair().pairDe(visiteurId, rencontreId);
        connexions.envoyer(pairId, MessageServeur.de(message.type(), rencontreId, data));
    }

    private static UUID rencontreObligatoire(MessageClient message) {
        if (message.rencontreId() == null) {
            throw new MessageInvalideException();
        }
        return message.rencontreId();
    }

    private static String texteObligatoire(MessageClient message, String champ, int tailleMax) {
        String texte = message.texte(champ);
        if (texte.isBlank() || texte.length() > tailleMax) {
            throw new MessageInvalideException();
        }
        return texte;
    }

    private static JsonNode candidat(MessageClient message) {
        JsonNode candidat = message.data() == null ? null : message.data().get(CANDIDAT);
        if (candidat == null || !candidat.isObject() || candidat.toString().length() > CANDIDAT_MAX) {
            throw new MessageInvalideException();
        }
        return candidat;
    }

    /** Arrivée, départ et coupures d'un visiteur. */
    @Component
    public record Presence(
            MaintenirPresenceUseCase maintenir, QuitterUseCase quitter, ReprendreUseCase reprendre) {
    }

    /** Ce qui n'est permis qu'entre les deux participants d'une rencontre. */
    @Component
    public record Echanges(
            TrouverPairUseCase pair, ObtenirAccesIceUseCase accesIce, ConverserUseCase converser) {
    }
}
