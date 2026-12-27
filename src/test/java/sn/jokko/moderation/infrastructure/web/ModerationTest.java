package sn.jokko.moderation.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import sn.jokko.acces.infrastructure.security.CookieVisiteur;
import sn.jokko.moderation.domain.command.SignalerCommand;
import sn.jokko.moderation.domain.exception.RencontreInconnueException;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.port.in.SignalerUseCase;
import sn.jokko.rencontre.domain.model.Recherche;
import sn.jokko.rencontre.domain.model.TypeAppel;
import sn.jokko.rencontre.domain.port.out.ConversationPort;
import sn.jokko.rencontre.domain.port.out.FileAttentePort;
import sn.jokko.shared.domain.model.MessageChat;
import sn.jokko.shared.domain.port.out.SuspensionPort;
import sn.jokko.support.IntegrationTest;
import sn.jokko.support.Visiteurs;

@IntegrationTest
class ModerationTest {

    private static final String SIGNALEMENTS = "/api/v1/signalements";
    private static final String MA_SANCTION = "/api/v1/sanctions/moi";
    private static final String CODE = "$.code";
    private static final String ID = "$.signalementId";
    private static final Recherche VIDEO = new Recherche("SN", TypeAppel.VIDEO);
    private static final String TEXTE = "{\"texte\": \"Je n'ai rien fait\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private CookieVisiteur cookies;

    @Autowired
    private SignalerUseCase signaler;

    @Autowired
    private SuspensionPort suspensions;

    @Autowired
    private ConversationPort conversations;

    @Autowired
    private FileAttentePort file;

    @Autowired
    private StringRedisTemplate redis;

    private Visiteurs visiteurs;
    private UUID cible;

    @BeforeEach
    void setUp() {
        visiteurs = new Visiteurs(jdbc);
        cible = visiteurs.nouveau();
    }

    @Test
    void should_keep_report_with_server_copy_of_chat() throws Exception {
        UUID auteur = visiteurs.nouveau();
        UUID rencontre = visiteurs.rencontre(auteur, cible, Instant.now());
        conversations.ajouter(rencontre, new MessageChat(cible, "un | deux", Instant.now()));
        conversations.ajouter(rencontre, new MessageChat(auteur, "arrête", Instant.now()));

        String corps = signalerParApi(auteur, rencontre, "CHANTAGE").andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        UUID id = UUID.fromString(JsonPath.read(corps, ID));
        assertThat(jdbc.sql("SELECT texte FROM message_signale WHERE signalement_id = ? ORDER BY rang")
                .param(id).query(String.class).list()).containsExactly("un | deux", "arrête");
        assertThat(jdbc.sql("SELECT gel FROM signalement WHERE id = ?").param(id).query(Boolean.class).single())
                .as("motif grave : preuve gelée").isTrue();
    }

    @Test
    void should_return_same_report_when_sent_twice() throws Exception {
        UUID auteur = visiteurs.nouveau();
        UUID rencontre = visiteurs.rencontre(auteur, cible, Instant.now());

        String premier = signalerParApi(auteur, rencontre, "SPAM").andReturn().getResponse().getContentAsString();

        signalerParApi(auteur, rencontre, "HAINE")
                .andExpect(status().isCreated())
                .andExpect(jsonPath(ID).value(JsonPath.<String>read(premier, ID)));
    }

    @Test
    void should_match_again_visitors_after_a_report_made_by_hand() {
        redis.delete(redis.keys("jokko:*"));
        UUID auteur = visiteurs.nouveau();
        signaler(auteur, cible);

        assertThat(file.apparier(auteur, VIDEO, UUID.randomUUID())).isEmpty();
        assertThat(file.apparier(cible, VIDEO, UUID.randomUUID()).orElseThrow().pairId()).isEqualTo(auteur);
        redis.delete(redis.keys("jokko:*"));
    }

    @Test
    void should_match_again_visitors_after_nudity_seen_by_image_analysis() {
        redis.delete(redis.keys("jokko:*"));
        UUID auteur = visiteurs.nouveau();
        signaler.signaler(SignalerCommand.parImage(
                auteur, visiteurs.rencontre(auteur, cible, Instant.now()), 0.97));

        assertThat(file.apparier(auteur, VIDEO, UUID.randomUUID())).isEmpty();
        assertThat(file.apparier(cible, VIDEO, UUID.randomUUID()).orElseThrow().pairId()).isEqualTo(auteur);
        redis.delete(redis.keys("jokko:*"));
    }

    @Test
    void should_refuse_report_from_someone_else_or_too_late() throws Exception {
        UUID auteur = visiteurs.nouveau();
        UUID ancienne = visiteurs.rencontre(auteur, cible, Instant.now().minus(Duration.ofMinutes(11)));

        signalerParApi(visiteurs.nouveau(), ancienne, "SPAM")
                .andExpect(status().isNotFound()).andExpect(jsonPath(CODE).value("RENCONTRE_INCONNUE"));
        signalerParApi(auteur, ancienne, "SPAM")
                .andExpect(status().isUnprocessableContent()).andExpect(jsonPath(CODE).value("SIGNALEMENT_TARDIF"));
        signalerParApi(auteur, ancienne, "INCONNU").andExpect(status().isBadRequest());
        mockMvc.perform(post(SIGNALEMENTS).contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isUnauthorized());
        SignalerCommand etranger = SignalerCommand.parPersonne(visiteurs.nouveau(), ancienne, Motif.SPAM);
        assertThatThrownBy(() -> signaler.signaler(etranger)).isInstanceOf(RencontreInconnueException.class);
    }

    @Test
    void should_ban_when_newcomers_report_too() {
        signaler(visiteurs.nouveau(), cible);
        signaler(visiteurs.nouveau(), cible);
        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();

        signaler(visiteurs.nouveau(), cible);

        assertThat(suspensions.suspenduJusqua(cible)).isPresent();
    }

    @Test
    void should_not_count_same_reporter_several_times() {
        UUID auteur = visiteurs.fiable();
        for (int i = 0; i < 4; i++) {
            signaler(auteur, cible);
        }

        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();
    }

    @Test
    void should_ban_once_when_reports_arrive_together() throws Exception {
        List<SignalerCommand> commandes = Stream.generate(visiteurs::fiable).limit(6)
                .map(auteur -> SignalerCommand.parPersonne(
                        auteur, visiteurs.rencontre(auteur, cible, Instant.now()), Motif.NUDITE))
                .toList();
        CountDownLatch depart = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<?>> envois = commandes.stream().<Future<?>>map(commande -> executor.submit(() -> {
                depart.await();
                return signaler.signaler(commande);
            })).toList();
            depart.countDown();
            for (Future<?> envoi : envois) {
                envoi.get();
            }
        }

        assertThat(nombreDeSanctions()).isEqualTo(1);
    }

    @Test
    void should_ban_again_for_same_time_and_forget_reports_already_punished() {
        for (int i = 0; i < 3; i++) {
            signaler(visiteurs.fiable(), cible);
        }
        assertThat(suspensions.suspenduJusqua(cible).orElseThrow())
                .isBetween(dans(Duration.ofHours(23)), dans(Duration.ofHours(25)));
        jdbc.sql("UPDATE sanction SET fin = debut + interval '1 microsecond' WHERE visiteur_id = ?")
                .param(cible).update();

        signaler(visiteurs.fiable(), cible);
        assertThat(suspensions.suspenduJusqua(cible)).as("un seul nouveau signalement").isEmpty();
        signaler(visiteurs.fiable(), cible);
        signaler(visiteurs.fiable(), cible);

        assertThat(suspensions.suspenduJusqua(cible).orElseThrow())
                .isBetween(dans(Duration.ofHours(23)), dans(Duration.ofHours(25)));
    }

    @Test
    void should_let_suspended_visitor_see_and_contest_once() throws Exception {
        UUID sanction = suspendre(cible);

        mockMvc.perform(get(MA_SANCTION).cookie(cookie(cible)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(sanction.toString()))
                .andExpect(jsonPath("$[0].contestable").value(true));
        contester(visiteurs.nouveau(), sanction).andExpect(status().isNotFound());
        contester(cible, sanction).andExpect(status().isNoContent());
        contester(cible, sanction)
                .andExpect(status().isConflict()).andExpect(jsonPath(CODE).value("DEJA_CONTESTEE"));
        mockMvc.perform(get(MA_SANCTION).cookie(cookie(cible)))
                .andExpect(jsonPath("$[0].contestable").value(false));
    }

    @Test
    void should_show_nothing_when_not_suspended() throws Exception {
        mockMvc.perform(get(MA_SANCTION).cookie(cookie(cible)))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    private void signaler(UUID auteur, UUID vise) {
        signaler.signaler(SignalerCommand.parPersonne(
                auteur, visiteurs.rencontre(auteur, vise, Instant.now()), Motif.NUDITE));
    }

    private UUID suspendre(UUID visiteur) {
        UUID id = UUID.randomUUID();
        jdbc.sql("INSERT INTO sanction (id, visiteur_id, rang, debut, fin) VALUES (?, ?, 1, ?, ?)")
                .params(id, visiteur, Instant.now().atOffset(ZoneOffset.UTC),
                        dans(Duration.ofHours(24)).atOffset(ZoneOffset.UTC))
                .update();
        return id;
    }

    private int nombreDeSanctions() {
        return jdbc.sql("SELECT count(*) FROM sanction WHERE visiteur_id = ?")
                .param(cible).query(Integer.class).single();
    }

    private ResultActions signalerParApi(UUID auteur, UUID rencontre, String motif) throws Exception {
        return mockMvc.perform(envoi(SIGNALEMENTS, auteur)
                .content("{\"rencontreId\": \"%s\", \"motif\": \"%s\"}".formatted(rencontre, motif)));
    }

    private ResultActions contester(UUID visiteur, UUID sanction) throws Exception {
        return mockMvc.perform(envoi("/api/v1/sanctions/" + sanction + "/contestations", visiteur).content(TEXTE));
    }

    private MockHttpServletRequestBuilder envoi(String chemin, UUID visiteur) {
        return post(chemin).contentType(MediaType.APPLICATION_JSON)
                .cookie(cookie(visiteur), new Cookie("XSRF-TOKEN", "jeton")).header("X-XSRF-TOKEN", "jeton");
    }

    private Cookie cookie(UUID visiteur) {
        return new Cookie(CookieVisiteur.NOM, cookies.creer(visiteur).getValue());
    }

    private static Instant dans(Duration duree) {
        return Instant.now().plus(duree);
    }
}
