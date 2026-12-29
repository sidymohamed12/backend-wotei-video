package sn.jokko.rencontre.infrastructure.websocket;

import jakarta.websocket.Session;
import java.io.IOException;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.adapter.standard.StandardWebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import sn.jokko.rencontre.infrastructure.config.RencontreProperties;
import sn.jokko.shared.domain.exception.DomainException;
import sn.jokko.shared.domain.port.out.SuspensionPort;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Une connexion par visiteur. Son identité vient du cookie vérifié à l'ouverture, jamais des messages. */
@Slf4j
@Component
@RequiredArgsConstructor
public class RencontreWebSocketHandler extends TextWebSocketHandler {

    public static final CloseStatus TROP_DE_MESSAGES = new CloseStatus(4429, "Trop de messages");

    public static final CloseStatus OUVERT_AILLEURS = new CloseStatus(4409, "Ouvert dans un autre onglet");

    /** Code envoyé par le navigateur quand il abandonne une connexion muette pour en ouvrir une autre. */
    public static final CloseStatus CONNEXION_PERDUE = new CloseStatus(4000, "Connexion perdue");

    /** Tout autre code est un départ voulu : onglet fermé, page rechargée, arrêt demandé. */
    private static final Set<Integer> COUPURES = Set.of(
            CONNEXION_PERDUE.getCode(),
            CloseStatus.NO_CLOSE_FRAME.getCode(),
            CloseStatus.SERVER_ERROR.getCode(),
            CloseStatus.SESSION_NOT_RELIABLE.getCode());

    private static final String CONNEXION = "connexion";
    private static final String LIMITES = "limites";
    private static final int TAILLE_MESSAGE_MAX = 20_000;
    private static final int DELAI_ENVOI_MS = 10_000;
    private static final int TAMPON_ENVOI = 512 * 1024;

    private final RouteurMessages routeur;
    private final ConnexionsVisiteurs connexions;
    private final SuspensionPort suspensions;
    private final RencontreProperties properties;
    private final JsonMapper jsonMapper;
    private volatile boolean serveurEnArret;

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws IOException {
        UUID visiteurId = visiteur(session);
        session.setTextMessageSizeLimit(TAILLE_MESSAGE_MAX);
        if (session instanceof StandardWebSocketSession standard) {
            standard.getNativeSession(Session.class).setMaxIdleTimeout(properties.silenceMax().toMillis());
        }
        session.getAttributes().put(LIMITES, new LimitesConnexion());
        WebSocketSession connexion =
                new ConcurrentWebSocketSessionDecorator(session, DELAI_ENVOI_MS, TAMPON_ENVOI);
        session.getAttributes().put(CONNEXION, connexion);
        Optional<WebSocketSession> ancienne = connexions.ajouter(visiteurId, connexion);
        // Une rencontre en cours attend que le visiteur la reprenne ou cherche quelqu'un d'autre.
        routeur.suspendre(visiteurId);
        if (ancienne.isPresent()) {
            ancienne.get().close(OUVERT_AILLEURS);
        }
        // Vérifié une fois la connexion connue : une sanction prononcée au même instant la trouve et la ferme.
        suspensions.suspenduJusqua(visiteurId).ifPresent(fin -> connexions.suspendre(visiteurId, fin));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage texte) throws IOException {
        LimitesConnexion limites = (LimitesConnexion) session.getAttributes().get(LIMITES);
        if (!limites.accepteMessage()) {
            session.close(TROP_DE_MESSAGES);
            return;
        }
        UUID visiteurId = visiteur(session);
        MessageClient message = lire(texte);
        if (message == null) {
            repondreErreur(visiteurId, null, new MessageInvalideException());
            return;
        }
        if (!limites.accepte(message.type())) {
            connexions.envoyer(visiteurId, MessageServeur.erreur(
                    message.rencontreId(), "TROP_RAPIDE", "Attendez un instant avant de recommencer."));
            return;
        }
        traiter(visiteurId, (String) session.getAttributes().get(PaysInterceptor.PAYS), message);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        UUID visiteurId = visiteur(session);
        // Retiré d'abord : un appariement simultané voit alors que ce visiteur est parti.
        WebSocketSession connexion = (WebSocketSession) session.getAttributes().get(CONNEXION);
        boolean remplacee = connexion == null || !connexions.retirer(visiteurId, connexion);
        if (remplacee || serveurEnArret) {
            return;
        }
        if (COUPURES.contains(status.getCode())) {
            routeur.suspendre(visiteurId);
        } else {
            routeur.deconnecter(visiteurId);
        }
    }

    /**
     * Le serveur ferme lui-même les connexions en s'arrêtant : les rencontres reprendront après son retour. Le site,
     * prévenu, attend plus longtemps qu'après une simple coupure.
     */
    @EventListener(ContextClosedEvent.class)
    public void preparerArret() {
        serveurEnArret = true;
        connexions.annoncerRedemarrage(properties.reprisePossible());
    }

    private void traiter(UUID visiteurId, String pays, MessageClient message) {
        try {
            routeur.traiter(visiteurId, pays, message);
        } catch (DomainException exception) {
            repondreErreur(visiteurId, message, exception);
        } catch (RuntimeException exception) {
            log.error("Échec du message {}", message.type(), exception);
            connexions.envoyer(visiteurId, MessageServeur.erreur(
                    message.rencontreId(), "ERREUR_INTERNE", "Une erreur inattendue est survenue."));
        }
    }

    private void repondreErreur(UUID visiteurId, MessageClient message, DomainException exception) {
        UUID rencontreId = message == null ? null : message.rencontreId();
        connexions.envoyer(visiteurId,
                MessageServeur.erreur(rencontreId, exception.code(), exception.getMessage()));
    }

    private MessageClient lire(TextMessage texte) {
        try {
            MessageClient message = jsonMapper.readValue(texte.getPayload(), MessageClient.class);
            boolean valide = message != null && message.v() == MessageClient.VERSION && message.type() != null;
            return valide ? message : null;
        } catch (JacksonException exception) {
            log.debug("Message illisible", exception);
            return null;
        }
    }

    private static UUID visiteur(WebSocketSession session) {
        return UUID.fromString(session.getPrincipal().getName());
    }
}
