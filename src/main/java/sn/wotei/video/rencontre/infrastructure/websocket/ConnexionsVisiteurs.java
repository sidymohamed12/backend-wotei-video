package sn.wotei.video.rencontre.infrastructure.websocket;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.SessionLimitExceededException;
import sn.wotei.video.rencontre.domain.model.Participation;
import sn.wotei.video.rencontre.domain.model.RaisonAnnoncee;
import sn.wotei.video.rencontre.domain.port.out.NotificationRencontrePort;
import tools.jackson.databind.json.JsonMapper;

/** Connexions ouvertes sur cette instance. Une seule instance suffit au volume prévu (ADR 0004). */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConnexionsVisiteurs implements NotificationRencontrePort {

    private static final int ARRONDI = 10;

    private final Map<UUID, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final JsonMapper jsonMapper;

    public void ajouter(UUID visiteurId, WebSocketSession session) {
        sessions.put(visiteurId, session);
    }

    public void retirer(UUID visiteurId) {
        sessions.remove(visiteurId);
    }

    /** Rend faux si le visiteur n'est plus joignable. */
    public boolean envoyer(UUID visiteurId, MessageServeur message) {
        WebSocketSession session = sessions.get(visiteurId);
        if (session == null || !session.isOpen()) {
            return false;
        }
        try {
            session.sendMessage(new TextMessage(jsonMapper.writeValueAsString(message)));
            return true;
        } catch (IOException | IllegalStateException | SessionLimitExceededException exception) {
            log.debug("Envoi impossible, type {}", message.type(), exception);
            return false;
        }
    }

    @Override
    public void enAttente(UUID visiteurId) {
        // Arrondi vers le bas : 0 signifie « moins de 10 ».
        int enLigne = sessions.size() / ARRONDI * ARRONDI;
        envoyer(visiteurId, MessageServeur.de("file.en-attente", null, Map.of("enLigneApprox", enLigne)));
    }

    @Override
    public boolean appariementTrouve(Participation participation) {
        Map<String, Object> data = Map.of(
                "role", participation.role(), "pair", Map.of("pays", participation.pays()));
        return envoyer(participation.visiteurId(),
                MessageServeur.de("appariement.trouve", participation.rencontreId(), data));
    }

    @Override
    public void rencontreTerminee(UUID visiteurId, UUID rencontreId, RaisonAnnoncee raison) {
        envoyer(visiteurId, MessageServeur.de("session.terminee", rencontreId, Map.of("raison", raison)));
    }
}
