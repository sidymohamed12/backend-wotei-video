package sn.wotei.video.rencontre.infrastructure.websocket;

import jakarta.websocket.Session;
import java.io.IOException;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.adapter.standard.StandardWebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import sn.wotei.video.rencontre.infrastructure.config.RencontreProperties;
import sn.wotei.video.shared.domain.exception.DomainException;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/** Une connexion par visiteur. Son identité vient du cookie vérifié à l'ouverture, jamais des messages. */
@Slf4j
@Component
@RequiredArgsConstructor
public class RencontreWebSocketHandler extends TextWebSocketHandler {

    public static final CloseStatus TROP_DE_MESSAGES = new CloseStatus(4429, "Trop de messages");

    public static final CloseStatus OUVERT_AILLEURS = new CloseStatus(4409, "Ouvert dans un autre onglet");

    private static final String CONNEXION = "connexion";
    private static final String LIMITES = "limites";
    private static final int TAILLE_MESSAGE_MAX = 20_000;
    private static final int DELAI_ENVOI_MS = 10_000;
    private static final int TAMPON_ENVOI = 512 * 1024;

    private final RouteurMessages routeur;
    private final ConnexionsVisiteurs connexions;
    private final RencontreProperties properties;
    private final JsonMapper jsonMapper;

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
        // Efface aussi ce qu'un arrêt brutal du serveur aurait laissé.
        routeur.deconnecter(visiteurId);
        if (ancienne.isPresent()) {
            ancienne.get().close(OUVERT_AILLEURS);
        }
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
        traiter(visiteurId, message);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        UUID visiteurId = visiteur(session);
        // Retiré d'abord : un appariement simultané voit alors que ce visiteur est parti.
        WebSocketSession connexion = (WebSocketSession) session.getAttributes().get(CONNEXION);
        if (connexion != null && connexions.retirer(visiteurId, connexion)) {
            routeur.deconnecter(visiteurId);
        }
    }

    private void traiter(UUID visiteurId, MessageClient message) {
        try {
            routeur.traiter(visiteurId, message);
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
