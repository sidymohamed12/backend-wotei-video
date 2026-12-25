package sn.wotei.video.rencontre.infrastructure.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.net.URI;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import sn.wotei.video.acces.domain.model.Visiteur;
import sn.wotei.video.acces.domain.port.out.VisiteurRepository;
import sn.wotei.video.acces.infrastructure.security.CookieVisiteur;
import sn.wotei.video.support.TestContainers;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** De vraies connexions WebSocket, comme deux navigateurs. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestContainers.class)
class RencontreWebSocketTest {

    private static final String REGLES = "2026-12";
    private static final String FRONT = "https://front.test";
    private static final String REJOINDRE = "{\"v\":1,\"type\":\"file.rejoindre\",\"data\":{\"pays\":\"SN\"}}";
    private static final String TROUVE = "appariement.trouve";
    private static final String TERMINEE = "session.terminee";
    private static final String RAISON = "raison";
    private static final String CHAT = "chat.message";
    private static final String ERREUR = "erreur";

    private final JsonMapper mapper = JsonMapper.builder().build();
    private final Client awa = new Client();
    private final Client moussa = new Client();
    private final Client intrus = new Client();

    @Autowired
    private VisiteurRepository visiteurs;

    @Autowired
    private CookieVisiteur cookies;

    @LocalServerPort
    private int port;

    @Autowired
    private StringRedisTemplate redis;

    @BeforeEach
    void viderRedis() {
        redis.delete(redis.keys("wotei:*"));
    }

    @AfterEach
    void fermer() throws Exception {
        awa.fermer();
        moussa.fermer();
        intrus.fermer();
    }

    @Test
    void should_connect_two_visitors_and_relay_only_between_them() throws Exception {
        UUID rencontre = mettreEnRelation();
        intrus.ouvrir(FRONT);

        awa.envoyer("rtc.offre", rencontre, "{\"sdp\":\"v=0\",\"cache\":\"x\"}");
        JsonNode offre = moussa.attendre("rtc.offre");
        assertThat(offre.path("data").path("sdp").asString()).isEqualTo("v=0");
        assertThat(offre.path("data").has("cache")).isFalse();

        moussa.envoyer("rtc.ice", rencontre, "{\"candidate\":{\"candidate\":\"c\",\"sdpMid\":\"0\"}}");
        assertThat(awa.attendre("rtc.ice").path("data").path("candidate").path("sdpMid").asString()).isEqualTo("0");

        awa.envoyer(CHAT, rencontre, "{\"texte\":\"appelle 77 123 45 67\"}");
        assertThat(moussa.attendre(CHAT).path("data").path("texte").asString()).isEqualTo("appelle [masqué]");

        intrus.envoyer(CHAT, rencontre, "{\"texte\":\"coucou\"}");
        assertThat(intrus.attendre(ERREUR).path("data").path("code").asString()).isEqualTo("RENCONTRE_INACTIVE");
    }

    @Test
    void should_give_ice_servers_to_participants() throws Exception {
        UUID rencontre = mettreEnRelation();

        awa.envoyer("rtc.serveurs-ice", rencontre, "{}");

        JsonNode data = awa.attendre("rtc.serveurs-ice").path("data");
        assertThat(data.path("iceTransportPolicy").asString()).isEqualTo("all");
        assertThat(data.path("iceServers").get(0).path("urls").get(0).asString()).startsWith("stun:");
    }

    @Test
    void should_tell_both_visitors_when_one_clicks_next() throws Exception {
        UUID rencontre = mettreEnRelation();

        awa.envoyer("session.suivant", rencontre, "{}");

        assertThat(awa.attendre(TERMINEE).path("data").path(RAISON).asString()).isEqualTo("SUIVANT");
        assertThat(moussa.attendre(TERMINEE).path("data").path(RAISON).asString()).isEqualTo("PAIR_PARTI");
    }

    @Test
    void should_tell_pair_when_connection_is_lost() throws Exception {
        mettreEnRelation();

        awa.fermer();

        assertThat(moussa.attendre(TERMINEE).path("data").path(RAISON).asString()).isEqualTo("PAIR_DECONNECTE");
    }

    @Test
    void should_answer_ping() throws Exception {
        awa.ouvrir(FRONT);

        awa.envoyer("{\"v\":1,\"type\":\"ping\"}");

        assertThat(awa.attendre("pong")).isNotNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "pas du json", "null", "[]", "{\"v\":2,\"type\":\"ping\"}", "{\"v\":1}", "{\"v\":1,\"type\":\"inconnu\"}",
        "{\"v\":1,\"type\":\"chat.message\",\"data\":{\"texte\":\"x\"}}",
        "{\"v\":1,\"type\":\"rtc.offre\",\"rencontreId\":\"abc\"}"
    })
    void should_answer_error_and_stay_open_when_message_is_invalid(String message) throws Exception {
        awa.ouvrir(FRONT);

        awa.envoyer(message);

        assertThat(awa.attendre(ERREUR).path("data").path("code").asString()).isEqualTo("MESSAGE_INVALIDE");
        awa.envoyer("{\"v\":1,\"type\":\"ping\"}");
        assertThat(awa.attendre("pong")).isNotNull();
    }

    @Test
    void should_refuse_closed_country() throws Exception {
        awa.ouvrir(FRONT);

        awa.envoyer("{\"v\":1,\"type\":\"file.rejoindre\",\"data\":{\"pays\":\"FR\"}}");

        assertThat(awa.attendre(ERREUR).path("data").path("code").asString()).isEqualTo("PAYS_FERME");
    }

    @Test
    void should_slow_down_chat_spam() throws Exception {
        UUID rencontre = mettreEnRelation();

        for (int i = 0; i < 5; i++) {
            awa.envoyer(CHAT, rencontre, "{\"texte\":\"spam\"}");
        }

        assertThat(awa.attendre(ERREUR).path("data").path("code").asString()).isEqualTo("TROP_RAPIDE");
    }

    @Test
    void should_close_connection_when_flooded() throws Exception {
        awa.ouvrir(FRONT);

        awa.inonder(300);

        assertThat(awa.fermeture.get(10, TimeUnit.SECONDS).getCode()).isEqualTo(4429);
    }

    @Test
    void should_refuse_visitor_without_valid_cookie() {
        assertThatThrownBy(() -> awa.ouvrir(FRONT, null)).hasStackTraceContaining("401");
        assertThatThrownBy(() -> awa.ouvrir(FRONT, "visiteur=" + UUID.randomUUID() + ".faux"))
                .hasStackTraceContaining("401");
    }

    @Test
    void should_refuse_visitor_who_has_not_accepted_current_rules() {
        String cookie = cookiePour("2020-01");

        assertThatThrownBy(() -> awa.ouvrir(FRONT, cookie)).hasStackTraceContaining("401");
    }

    @Test
    void should_keep_only_last_connection_of_a_visitor() throws Exception {
        String cookie = cookiePour(REGLES);
        awa.ouvrir(FRONT, cookie);
        awa.envoyer(REJOINDRE);
        awa.attendre("file.en-attente");

        moussa.ouvrir(FRONT, cookie);

        assertThat(awa.fermeture.get(5, TimeUnit.SECONDS).getCode()).isEqualTo(4409);
        moussa.envoyer("{\"v\":1,\"type\":\"ping\"}");
        assertThat(moussa.attendre("pong")).isNotNull();
        intrus.ouvrir(FRONT);
        intrus.envoyer(REJOINDRE);
        intrus.attendre("file.en-attente");
        moussa.envoyer(REJOINDRE);
        assertThat(moussa.attendre(TROUVE)).isNotNull();
    }

    @Test
    void should_refuse_foreign_origin() {
        assertThatThrownBy(() -> awa.ouvrir("https://mechant.test")).hasStackTraceContaining("403");
    }

    private String cookiePour(String reglesVersion) {
        UUID visiteurId = UUID.randomUUID();
        visiteurs.enregistrer(new Visiteur(visiteurId, "SN", reglesVersion, Instant.now()));
        ResponseCookie cookie = cookies.creer(visiteurId);
        return cookie.getName() + "=" + cookie.getValue();
    }

    private UUID mettreEnRelation() throws Exception {
        awa.ouvrir(FRONT);
        moussa.ouvrir(FRONT);
        awa.envoyer(REJOINDRE);
        assertThat(awa.attendre("file.en-attente").path("data").path("enLigneApprox").asInt()).isZero();
        moussa.envoyer(REJOINDRE);
        JsonNode chezMoussa = moussa.attendre(TROUVE);
        JsonNode chezAwa = awa.attendre(TROUVE);
        assertThat(chezMoussa.path("data").path("role").asString()).isEqualTo("INITIATEUR");
        assertThat(chezAwa.path("data").path("role").asString()).isEqualTo("REPONDANT");
        assertThat(chezAwa.path("rencontreId")).isEqualTo(chezMoussa.path("rencontreId"));
        return UUID.fromString(chezAwa.path("rencontreId").asString());
    }

    private final class Client extends TextWebSocketHandler {

        private static final int ATTENTE_SECONDES = 5;

        private final BlockingQueue<String> recus = new LinkedBlockingQueue<>();
        private final CompletableFuture<CloseStatus> fermeture = new CompletableFuture<>();
        private WebSocketSession session;

        void ouvrir(String origine) throws Exception {
            ouvrir(origine, cookiePour(REGLES));
        }

        void ouvrir(String origine, String cookie) throws Exception {
            WebSocketHttpHeaders entetes = new WebSocketHttpHeaders();
            entetes.set(HttpHeaders.ORIGIN, origine);
            if (cookie != null) {
                entetes.set(HttpHeaders.COOKIE, cookie);
            }
            session = new StandardWebSocketClient()
                    .execute(this, entetes, URI.create("ws://localhost:" + port + "/ws/v1"))
                    .get(ATTENTE_SECONDES, TimeUnit.SECONDS);
        }

        void envoyer(String message) throws Exception {
            session.sendMessage(new TextMessage(message));
        }

        void envoyer(String type, UUID rencontre, String data) throws Exception {
            envoyer("{\"v\":1,\"type\":\"%s\",\"rencontreId\":\"%s\",\"data\":%s}".formatted(type, rencontre, data));
        }

        /** Le serveur peut couper pendant l'envoi : c'est le résultat attendu. */
        void inonder(int nombre) {
            try {
                for (int i = 0; i < nombre; i++) {
                    envoyer("{\"v\":1,\"type\":\"ping\"}");
                }
            } catch (Exception exception) {
                assertThat(exception).isNotNull();
            }
        }

        /** Ignore les messages d'un autre type reçus avant. */
        JsonNode attendre(String type) throws Exception {
            while (true) {
                String recu = recus.poll(ATTENTE_SECONDES, TimeUnit.SECONDS);
                assertThat(recu).as("message %s attendu", type).isNotNull();
                JsonNode message = mapper.readTree(recu);
                if (type.equals(message.path("type").asString())) {
                    return message;
                }
            }
        }

        void fermer() throws Exception {
            if (session != null) {
                session.close();
            }
        }

        @Override
        protected void handleTextMessage(WebSocketSession source, TextMessage message) {
            recus.add(message.getPayload());
        }

        @Override
        public void afterConnectionClosed(WebSocketSession source, CloseStatus status) {
            fermeture.complete(status);
        }
    }
}
