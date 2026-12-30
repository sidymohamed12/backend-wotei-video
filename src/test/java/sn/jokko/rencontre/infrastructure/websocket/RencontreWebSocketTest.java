package sn.jokko.rencontre.infrastructure.websocket;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import java.net.InetAddress;
import java.net.URI;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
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
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.client.RestClient;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketHttpHeaders;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import sn.jokko.acces.domain.model.Visiteur;
import sn.jokko.acces.domain.port.in.EffacerVisiteurUseCase;
import sn.jokko.acces.domain.port.out.VisiteurRepository;
import sn.jokko.acces.infrastructure.security.CookieVisiteur;
import sn.jokko.moderation.domain.command.SignalerCommand;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.port.in.SignalerUseCase;
import sn.jokko.rencontre.infrastructure.config.RencontreProperties;
import sn.jokko.shared.domain.port.out.AdresseVisiteurPort;
import sn.jokko.support.TestContainers;
import sn.jokko.support.Visiteurs;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** De vraies connexions WebSocket, comme deux navigateurs. */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(TestContainers.class)
class RencontreWebSocketTest {

    private static final String REGLES = "2026-12-30";
    private static final String FRONT = "https://front.test";
    private static final String REJOINDRE = "{\"v\":1,\"type\":\"file.rejoindre\"}";
    private static final String REJOINDRE_VOCAL =
            "{\"v\":1,\"type\":\"file.rejoindre\",\"data\":{\"appel\":\"VOCAL\"}}";
    private static final String TROUVE = "appariement.trouve";
    private static final String TERMINEE = "session.terminee";
    private static final String REPRENDRE = "session.reprendre";
    private static final String REPRISE_OK = "session.reprise-ok";
    private static final String INSTABLE = "session.pair-instable";
    private static final String REVENU = "session.pair-revenu";
    private static final String SUSPENDU = "moderation.suspendu";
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

    @Autowired
    private EffacerVisiteurUseCase effacer;

    @Autowired
    private SignalerUseCase signaler;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private AdresseVisiteurPort adresses;

    @Autowired
    private ConnexionsVisiteurs connexions;

    @Autowired
    private RencontreProperties properties;

    @LocalServerPort
    private int port;

    @Autowired
    private StringRedisTemplate redis;

    @BeforeEach
    void nettoyer() {
        redis.delete(redis.keys("jokko:*"));
        // Tous les clients ont la même adresse IP : un bannissement toucherait les tests suivants, et l'adresse
        // passerait pour celle d'un réseau partagé.
        jdbc.sql("DELETE FROM sanction").update();
        jdbc.sql("DELETE FROM signalement").update();
        jdbc.sql("UPDATE visiteur SET ip_empreinte = NULL").update();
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

    /** Seulement l'annonce : un vrai arrêt couperait les autres tests. */
    @Test
    void should_announce_restart_to_everyone_connected() throws Exception {
        mettreEnRelation();

        connexions.annoncerRedemarrage(properties.reprisePossible());

        for (Client client : List.of(awa, moussa)) {
            assertThat(client.attendre("serveur.redemarrage").path("data").path("reprisePossible").asLong())
                    .isPositive()
                    .isLessThan(properties.dureeEtat().toSeconds());
        }
    }

    @Test
    void should_resume_encounter_after_short_loss() throws Exception {
        String cookie = cookiePour(REGLES);
        UUID rencontre = mettreEnRelation(cookie);

        awa.couper();
        assertThat(moussa.attendre(INSTABLE).path("data").path("delaiMax").asInt()).isEqualTo(2);
        awa.ouvrir(FRONT, cookie);
        awa.envoyer(REPRENDRE, rencontre, "{}");

        assertThat(awa.attendre(REPRISE_OK).path("rencontreId").asString()).isEqualTo(rencontre.toString());
        moussa.attendre(REVENU);
        moussa.envoyer(CHAT, rencontre, "{\"texte\":\"re\"}");
        assertThat(awa.attendre(CHAT)).isNotNull();
        assertThat(moussa.recoitAvant(TERMINEE, 3)).as("le délai est bien annulé").isFalse();
    }

    @Test
    void should_resume_when_server_has_not_noticed_the_loss() throws Exception {
        String cookie = cookiePour(REGLES);
        UUID rencontre = mettreEnRelation(cookie);

        intrus.ouvrir(FRONT, cookie);
        intrus.envoyer(REPRENDRE, rencontre, "{}");

        intrus.attendre(REPRISE_OK);
        moussa.attendre(REVENU);
        assertThat(moussa.recoitAvant(TERMINEE, 3)).isFalse();
    }

    @Test
    void should_end_encounter_when_visitor_does_not_come_back() throws Exception {
        String cookie = cookiePour(REGLES);
        UUID rencontre = mettreEnRelation(cookie);

        awa.couper();

        moussa.attendre(INSTABLE);
        assertThat(moussa.attendre(TERMINEE).path("data").path(RAISON).asString()).isEqualTo("PAIR_DECONNECTE");
        awa.ouvrir(FRONT, cookie);
        awa.envoyer(REPRENDRE, rencontre, "{}");
        assertThat(awa.attendre(TERMINEE).path("rencontreId").asString()).isEqualTo(rencontre.toString());
    }

    @Test
    void should_end_suspended_encounter_when_visitor_looks_for_someone_else() throws Exception {
        String cookie = cookiePour(REGLES);
        mettreEnRelation(cookie);

        awa.couper();
        awa.ouvrir(FRONT, cookie);
        awa.envoyer(REJOINDRE);

        assertThat(moussa.attendre(TERMINEE).path("data").path(RAISON).asString()).isEqualTo("PAIR_DECONNECTE");
        assertThat(awa.attendre("file.en-attente")).isNotNull();
        attendreUnePersonneDansLaFile();
    }

    @Test
    void should_not_let_a_stranger_resume_an_encounter() throws Exception {
        UUID rencontre = mettreEnRelation();
        intrus.ouvrir(FRONT);

        intrus.envoyer(REPRENDRE, rencontre, "{}");

        intrus.attendre(TERMINEE);
        assertThat(moussa.recoitAvant(TERMINEE, 1)).isFalse();
    }

    @Test
    void should_end_encounter_and_keep_chat_when_reported() throws Exception {
        UUID visiteurAwa = UUID.randomUUID();
        UUID rencontre = mettreEnRelation(cookiePour(visiteurAwa, REGLES));
        moussa.envoyer(CHAT, rencontre, "{\"texte\":\"menace\"}");
        awa.attendre(CHAT);

        UUID signalement = signaler.signaler(SignalerCommand.parPersonne(visiteurAwa, rencontre, Motif.CHANTAGE)).id();

        assertThat(moussa.attendre(TERMINEE).path("data").path(RAISON).asString())
                .isEqualTo("PAIR_PARTI");
        JsonNode avertissement = moussa.attendre("moderation.signale");
        assertThat(avertissement.path("data").isEmpty()).as("ni motif ni auteur").isTrue();
        assertThat(awa.attendre(TERMINEE).path("data").path(RAISON).asString()).isEqualTo("SUIVANT");
        assertThat(jdbc.sql("SELECT raison_fin FROM rencontre WHERE id = ?")
                .param(rencontre).query(String.class).single()).isEqualTo("SIGNALEMENT");
        assertThat(jdbc.sql("SELECT texte FROM message_signale WHERE signalement_id = ?")
                .param(signalement).query(String.class).list()).containsExactly("menace");
    }

    @Test
    void should_cut_suspended_visitor_and_keep_him_out() throws Exception {
        UUID cible = UUID.randomUUID();
        String cookie = cookiePour(cible, REGLES);
        Visiteurs base = new Visiteurs(jdbc);
        UUID dernierAuteur = base.fiable();
        UUID rencontre = mettreEnRelation(cookie, cookieDe(dernierAuteur));

        for (int i = 0; i < 2; i++) {
            UUID auteur = base.nouveau();
            signaler.signaler(SignalerCommand.parPersonne(
                    auteur, base.rencontre(auteur, cible, Instant.now()), Motif.NUDITE));
        }
        adresses.retenir(dernierAuteur, InetAddress.getByName("198.51.100.9"));
        signaler.signaler(SignalerCommand.parPersonne(dernierAuteur, rencontre, Motif.NUDITE));

        assertThat(awa.attendre(SUSPENDU).path("data").path("jusqua").asString()).isNotBlank();
        assertThat(awa.fermeture.get(5, TimeUnit.SECONDS).getCode()).isEqualTo(4403);
        assertThat(moussa.attendre(TERMINEE).path("data").path(RAISON).asString()).isEqualTo("SUIVANT");
        assertThat(jdbc.sql("SELECT raison_fin FROM rencontre WHERE id = ?")
                .param(rencontre).query(String.class).single()).isEqualTo("SIGNALEMENT");
        intrus.ouvrir(FRONT, cookie);
        intrus.attendre(SUSPENDU);
        assertThat(intrus.fermeture.get(5, TimeUnit.SECONDS).getCode()).isEqualTo(4403);
        Client autreCookie = new Client();
        autreCookie.ouvrir(FRONT);
        autreCookie.attendre(SUSPENDU);
        assertThat(autreCookie.fermeture.get(5, TimeUnit.SECONDS).getCode()).as("même adresse IP").isEqualTo(4403);
    }

    @Test
    void should_close_connection_of_erased_visitor() throws Exception {
        UUID visiteurId = UUID.randomUUID();
        visiteurs.enregistrer(new Visiteur(visiteurId, "SN", REGLES, Instant.now()));
        awa.ouvrir(FRONT, CookieVisiteur.NOM + "=" + cookies.creer(visiteurId).getValue());
        awa.envoyer(REJOINDRE);
        awa.attendre("file.en-attente");

        effacer.effacer(visiteurId);

        assertThat(awa.fermeture.get(5, TimeUnit.SECONDS).getCode()).isEqualTo(4401);
        assertThat(visiteurs.trouver(visiteurId)).isEmpty();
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
        "{\"v\":1,\"type\":\"rtc.offre\",\"rencontreId\":\"abc\"}",
        "{\"v\":1,\"type\":\"file.rejoindre\",\"data\":{\"appel\":\"FAX\"}}"
    })
    void should_answer_error_and_stay_open_when_message_is_invalid(String message) throws Exception {
        awa.ouvrir(FRONT);

        awa.envoyer(message);

        assertThat(awa.attendre(ERREUR).path("data").path("code").asString()).isEqualTo("MESSAGE_INVALIDE");
        awa.envoyer("{\"v\":1,\"type\":\"ping\"}");
        assertThat(awa.attendre("pong")).isNotNull();
    }

    @Test
    void should_announce_both_countries_and_ignore_the_one_sent_by_the_browser() throws Exception {
        awa.ouvrir(FRONT);
        moussa.ouvrir(FRONT);

        awa.envoyer("{\"v\":1,\"type\":\"file.rejoindre\",\"data\":{\"pays\":\"FR\"}}");
        moussa.envoyer(REJOINDRE);

        JsonNode trouve = moussa.attendre(TROUVE).path("data");
        assertThat(trouve.path("pays").asString()).isEqualTo("SN");
        assertThat(trouve.path("pair").path("pays").asString()).isEqualTo("SN");
    }

    @Test
    void should_match_voice_calls_together_and_leave_video_alone() throws Exception {
        awa.ouvrir(FRONT);
        moussa.ouvrir(FRONT);
        intrus.ouvrir(FRONT);

        awa.envoyer(REJOINDRE);
        awa.attendre("file.en-attente");
        attendreUnePersonneDansLaFile();
        moussa.envoyer(REJOINDRE_VOCAL);
        intrus.envoyer(REJOINDRE_VOCAL);

        assertThat(moussa.attendre(TROUVE).path("rencontreId"))
                .isEqualTo(intrus.attendre(TROUVE).path("rencontreId"));
        assertThat(awa.recoitAvant(TROUVE, 1)).isFalse();
    }

    @Test
    void should_count_connected_visitors_once_and_tell_everyone() throws Exception {
        String cookie = cookiePour(REGLES);
        awa.ouvrir(FRONT, cookie);
        moussa.ouvrir(FRONT);
        attendreEnLigne(2);

        intrus.ouvrir(FRONT, cookie);
        awa.fermeture.get(5, TimeUnit.SECONDS);
        attendreEnLigne(2);

        moussa.fermer();
        attendreEnLigne(1);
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
        attendreUnePersonneDansLaFile();

        moussa.ouvrir(FRONT, cookie);

        assertThat(awa.fermeture.get(5, TimeUnit.SECONDS).getCode()).isEqualTo(4409);
        moussa.envoyer("{\"v\":1,\"type\":\"ping\"}");
        assertThat(moussa.attendre("pong")).isNotNull();
        intrus.ouvrir(FRONT);
        intrus.envoyer(REJOINDRE);
        intrus.attendre("file.en-attente");
        attendreUnePersonneDansLaFile();
        moussa.envoyer(REJOINDRE);
        assertThat(moussa.attendre(TROUVE)).isNotNull();
    }

    @Test
    void should_refuse_foreign_origin() {
        assertThatThrownBy(() -> awa.ouvrir("https://mechant.test")).hasStackTraceContaining("403");
    }

    private String cookiePour(String reglesVersion) {
        return cookiePour(UUID.randomUUID(), reglesVersion);
    }

    private String cookiePour(UUID visiteurId, String reglesVersion) {
        visiteurs.enregistrer(new Visiteur(visiteurId, "SN", reglesVersion, Instant.now()));
        return cookieDe(visiteurId);
    }

    private String cookieDe(UUID visiteurId) {
        ResponseCookie cookie = cookies.creer(visiteurId);
        return cookie.getName() + "=" + cookie.getValue();
    }

    private UUID mettreEnRelation() throws Exception {
        return mettreEnRelation(cookiePour(REGLES));
    }

    private UUID mettreEnRelation(String cookieAwa) throws Exception {
        return mettreEnRelation(cookieAwa, cookiePour(REGLES));
    }

    private UUID mettreEnRelation(String cookieAwa, String cookieMoussa) throws Exception {
        awa.ouvrir(FRONT, cookieAwa);
        moussa.ouvrir(FRONT, cookieMoussa);
        awa.envoyer(REJOINDRE);
        awa.attendre("file.en-attente");
        attendreUnePersonneDansLaFile();
        moussa.envoyer(REJOINDRE);
        JsonNode chezMoussa = moussa.attendre(TROUVE);
        JsonNode chezAwa = awa.attendre(TROUVE);
        assertThat(chezMoussa.path("data").path("role").asString()).isEqualTo("INITIATEUR");
        assertThat(chezAwa.path("data").path("role").asString()).isEqualTo("REPONDANT");
        assertThat(chezAwa.path("rencontreId")).isEqualTo(chezMoussa.path("rencontreId"));
        return UUID.fromString(chezAwa.path("rencontreId").asString());
    }

    /** Sans cookie, comme l'accueil. L'attente laisse partir les connexions du test précédent. */
    private void attendreEnLigne(int nombre) {
        RestClient accueil = RestClient.create("http://localhost:" + port);
        await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> assertThat(accueil.get()
                .uri("/api/v1/statistiques/en-ligne").retrieve().body(String.class))
                .isEqualTo("{\"enLigne\":" + nombre + "}"));
    }

    /**
     * « file.en-attente » part avant l'inscription dans la file. Sans cette attente, les rôles peuvent s'inverser,
     * ou la personne s'inscrire pendant le test suivant.
     */
    private void attendreUnePersonneDansLaFile() {
        await().atMost(Duration.ofSeconds(5))
                .until(() -> Long.valueOf(1).equals(redis.opsForZSet().zCard("jokko:file")));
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

        boolean recoitAvant(String type, int secondes) throws Exception {
            long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(secondes);
            while (true) {
                String recu = recus.poll(limite - System.nanoTime(), TimeUnit.NANOSECONDS);
                if (recu == null) {
                    return false;
                }
                if (type.equals(mapper.readTree(recu).path("type").asString())) {
                    return true;
                }
            }
        }

        /** Comme un navigateur qui abandonne une connexion muette. */
        void couper() throws Exception {
            session.close(RencontreWebSocketHandler.CONNEXION_PERDUE);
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
