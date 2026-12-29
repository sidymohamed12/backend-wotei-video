package sn.jokko.rencontre.infrastructure.websocket;

import java.io.IOException;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.SessionLimitExceededException;
import sn.jokko.rencontre.domain.model.Participation;
import sn.jokko.rencontre.domain.model.RaisonAnnoncee;
import sn.jokko.rencontre.domain.port.out.ConnexionsPort;
import sn.jokko.rencontre.domain.port.out.NotificationRencontrePort;
import tools.jackson.databind.json.JsonMapper;

/** Connexions ouvertes sur cette instance. Une seule instance suffit au volume prévu (ADR 0004). */
@Slf4j
@Component
@RequiredArgsConstructor
public class ConnexionsVisiteurs implements NotificationRencontrePort, ConnexionsPort {

    public static final CloseStatus SUSPENDU = new CloseStatus(4403, "Suspendu");
    public static final CloseStatus EFFACE = new CloseStatus(4401, "Visiteur effacé");

    private final Map<UUID, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final JsonMapper jsonMapper;

    /** Un visiteur n'a qu'une connexion : rend celle qui vient d'être remplacée. */
    public Optional<WebSocketSession> ajouter(UUID visiteurId, WebSocketSession session) {
        return Optional.ofNullable(sessions.put(visiteurId, session));
    }

    /** Rend faux si une connexion plus récente a déjà pris la place. */
    public boolean retirer(UUID visiteurId, WebSocketSession session) {
        return sessions.remove(visiteurId, session);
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
        envoyer(visiteurId, MessageServeur.de("file.en-attente", null, Map.of()));
    }

    @Override
    public int nombre() {
        return sessions.size();
    }

    @Override
    public boolean appariementTrouve(Participation participation) {
        Map<String, Object> data = Map.of(
                "role", participation.role(), "pays", participation.pays(),
                "pair", Map.of("pays", participation.paysPair()));
        return envoyer(participation.visiteurId(),
                MessageServeur.de("appariement.trouve", participation.rencontreId(), data));
    }

    @Override
    public void pairInstable(Participation participation, Duration delai) {
        envoyer(participation.visiteurId(), MessageServeur.de(
                "session.pair-instable", participation.rencontreId(), Map.of("delaiMax", delai.toSeconds())));
    }

    @Override
    public void repriseAcceptee(Participation participation, boolean pairPresent) {
        envoyer(participation.visiteurId(), MessageServeur.de(
                "session.reprise-ok", participation.rencontreId(), Map.of("pairPresent", pairPresent)));
    }

    @Override
    public boolean pairRevenu(Participation participation) {
        return envoyer(participation.visiteurId(),
                MessageServeur.de("session.pair-revenu", participation.rencontreId(), Map.of()));
    }

    @Override
    public void prevenirSignalement(UUID visiteurId) {
        envoyer(visiteurId, MessageServeur.de("moderation.signale", null, Map.of()));
    }

    public void annoncerRedemarrage(Duration reprisePossible) {
        MessageServeur annonce = MessageServeur.de(
                "serveur.redemarrage", null, Map.of("reprisePossible", reprisePossible.toSeconds()));
        sessions.keySet().forEach(visiteurId -> envoyer(visiteurId, annonce));
    }

    @Override
    public void suspendre(UUID visiteurId, Instant fin) {
        envoyer(visiteurId, MessageServeur.de("moderation.suspendu", null, Map.of("jusqua", fin)));
        fermer(visiteurId, SUSPENDU);
    }

    @Override
    public void oublier(UUID visiteurId) {
        fermer(visiteurId, EFFACE);
    }

    private void fermer(UUID visiteurId, CloseStatus raison) {
        WebSocketSession session = sessions.get(visiteurId);
        if (session == null) {
            return;
        }
        try {
            session.close(raison);
        } catch (IOException exception) {
            log.warn("Connexion mal fermée, code {}", raison.getCode(), exception);
        }
    }

    @Override
    public void rencontreTerminee(UUID visiteurId, UUID rencontreId, RaisonAnnoncee raison) {
        envoyer(visiteurId, MessageServeur.de("session.terminee", rencontreId, Map.of("raison", raison)));
    }
}
