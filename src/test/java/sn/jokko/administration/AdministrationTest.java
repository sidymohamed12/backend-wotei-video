package sn.jokko.administration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import sn.jokko.acces.infrastructure.security.CookieVisiteur;
import sn.jokko.administration.infrastructure.security.CookieAdmin;
import sn.jokko.moderation.domain.command.ContesterCommand;
import sn.jokko.moderation.domain.command.SignalerCommand;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.port.in.SanctionPersonnelleUseCase;
import sn.jokko.moderation.domain.port.in.SignalerUseCase;
import sn.jokko.moderation.infrastructure.scheduling.AlertesTask;
import sn.jokko.rencontre.domain.port.out.ConversationPort;
import sn.jokko.shared.domain.model.MessageChat;
import sn.jokko.shared.domain.port.out.MessageAdminPort;
import sn.jokko.shared.domain.port.out.SuspensionPort;
import sn.jokko.support.IntegrationTest;
import sn.jokko.support.Visiteurs;

@IntegrationTest
class AdministrationTest {

    private static final String CONNEXIONS = "/api/v1/admin/connexions";
    private static final String CODES = CONNEXIONS + "/codes";
    private static final String ALERTES = "/api/v1/admin/alertes";
    private static final String CONTESTATIONS = "/api/v1/admin/contestations";
    private static final String MOT_DE_PASSE = "mot-de-passe-de-test";
    private static final String CODE = "$.code";
    private static final String REFUSEE = "CONNEXION_REFUSEE";
    private static final String TEXTE_CHAT = "envoie l'argent";
    private static final Pattern SIX_CHIFFRES = Pattern.compile("\\d{6}");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private CookieVisiteur cookies;

    @Autowired
    private SignalerUseCase signaler;

    @Autowired
    private SanctionPersonnelleUseCase sanctions;

    @Autowired
    private SuspensionPort suspensions;

    @Autowired
    private ConversationPort conversations;

    @Autowired
    private AlertesTask alertes;

    @MockitoBean
    private MessageAdminPort messages;

    private Visiteurs visiteurs;
    private UUID cible;

    @BeforeEach
    void setUp() {
        visiteurs = new Visiteurs(jdbc);
        cible = visiteurs.nouveau();
        jdbc.sql("DELETE FROM signalement").update();
        jdbc.sql("DELETE FROM contestation").update();
    }

    @Test
    void should_open_session_with_password_then_code_and_close_it() throws Exception {
        Cookie session = connecter();

        appeler(get(ALERTES).cookie(session)).andExpect(status().isOk());
        appeler(delete(CONNEXIONS).cookie(session)).andExpect(status().isForbidden());
        appeler(csrf(delete(CONNEXIONS), session))
                .andExpect(status().isNoContent()).andExpect(cookie().maxAge(CookieAdmin.NOM, 0));
        appeler(get(ALERTES).cookie(session)).andExpect(status().isUnauthorized());
    }

    @Test
    void should_protect_session_cookie() throws Exception {
        UUID demande = demander();

        confirmer(demande, codeRecu())
                .andExpect(cookie().httpOnly(CookieAdmin.NOM, true))
                .andExpect(cookie().secure(CookieAdmin.NOM, true))
                .andExpect(cookie().sameSite(CookieAdmin.NOM, "Strict"))
                .andExpect(cookie().path(CookieAdmin.NOM, "/api/v1/admin"));
    }

    @Test
    void should_not_send_code_when_password_is_wrong() throws Exception {
        clearInvocations(messages);

        demanderAvec("faux").andExpect(status().isForbidden()).andExpect(jsonPath(CODE).value(REFUSEE));

        verify(messages, never()).envoyerEnPrive(anyString());
    }

    @Test
    void should_refuse_right_code_after_too_many_wrong_ones() throws Exception {
        UUID demande = demander();
        String code = codeRecu();
        String faux = "000000".equals(code) ? "000001" : "000000";
        for (int i = 0; i < 5; i++) {
            confirmer(demande, faux).andExpect(status().isForbidden()).andExpect(jsonPath(CODE).value(REFUSEE));
        }

        confirmer(demande, code).andExpect(status().isForbidden());
    }

    @Test
    void should_open_a_single_session_with_same_code() throws Exception {
        UUID demande = demander();
        String code = codeRecu();
        Callable<Integer> envoi = () -> confirmer(demande, code).andReturn().getResponse().getStatus();

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            Future<Integer> a = executor.submit(envoi);
            Future<Integer> b = executor.submit(envoi);
            assertThat(Stream.of(a.get(), b.get())).containsExactlyInAnyOrder(204, 403);
        }
    }

    @Test
    void should_say_so_when_code_cannot_be_sent() throws Exception {
        doThrow(new DataAccessResourceFailureException("panne")).when(messages).envoyerEnPrive(anyString());

        demanderAvec(MOT_DE_PASSE).andExpect(status().isServiceUnavailable());
    }

    @Test
    void should_refuse_everyone_but_admin() throws Exception {
        Cookie visiteur = new Cookie(CookieVisiteur.NOM, cookies.creer(cible).getValue());
        for (String chemin : new String[] {ALERTES, ALERTES + "/" + cible, CONTESTATIONS}) {
            appeler(get(chemin)).andExpect(status().isUnauthorized());
            appeler(get(chemin).cookie(new Cookie(CookieAdmin.NOM, "invente")))
                    .andExpect(status().isUnauthorized());
            appeler(get(chemin).cookie(visiteur)).andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/api/v1/sanctions/moi").cookie(connecter())).andExpect(status().isUnauthorized());
    }

    @Test
    void should_show_alert_with_chat_and_suspend_for_longest_time() throws Exception {
        Cookie session = connecter();
        UUID alerte = signalerChantage();

        appeler(get(ALERTES).cookie(session)).andExpect(jsonPath("$[0].id").value(alerte.toString()));
        appeler(get(ALERTES + "/" + alerte).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dossier.messages[0].texte").value(TEXTE_CHAT))
                .andExpect(jsonPath("$.dossier.messages[0].deLaCible").value(true))
                .andExpect(jsonPath("$.cibleSuspendue").value(false));
        traiter(session, alerte, true, false).andExpect(status().isNoContent());
        traiter(session, alerte, true, false)
                .andExpect(status().isConflict()).andExpect(jsonPath(CODE).value("DEJA_TRAITE"));

        assertThat(suspensions.suspenduJusqua(cible).orElseThrow())
                .isAfter(Instant.now().plus(Duration.ofDays(29)));
        assertThat(gele(alerte)).isFalse();
        assertThat(journal(alerte)).containsExactly("ALERTE_LUE", "ALERTE_TRAITEE_SUSPENSION");
        appeler(get(ALERTES).cookie(session)).andExpect(jsonPath("$").isEmpty());
        appeler(get(ALERTES + "?traitees=true").cookie(session))
                .andExpect(jsonPath("$[0].traitee").value(true));
    }

    @Test
    void should_keep_evidence_without_suspending_when_admin_says_so() throws Exception {
        UUID alerte = signalerChantage();

        traiter(connecter(), alerte, false, true).andExpect(status().isNoContent());

        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();
        assertThat(gele(alerte)).isTrue();
    }

    @Test
    void should_lift_suspension_and_forget_it_when_contest_is_accepted() throws Exception {
        Cookie session = connecter();
        UUID contestation = suspendreEtContester();

        appeler(get(CONTESTATIONS + "/" + contestation).cookie(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.texte").value("Je n'ai rien fait"))
                .andExpect(jsonPath("$.dossiers.length()").value(3));
        decider(session, contestation, "ANNULEE").andExpect(status().isNoContent());
        decider(session, contestation, "MAINTENUE").andExpect(status().isConflict());

        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();
        signaler(visiteurs.fiable(), Motif.SPAM);
        assertThat(suspensions.suspenduJusqua(cible)).as("anciens signalements oubliés").isEmpty();
    }

    @Test
    void should_keep_suspension_when_contest_is_refused() throws Exception {
        Cookie session = connecter();
        UUID contestation = suspendreEtContester();

        decider(session, contestation, "MAINTENUE").andExpect(status().isNoContent());

        assertThat(suspensions.suspenduJusqua(cible)).isPresent();
        appeler(get(CONTESTATIONS).cookie(session)).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void should_answer_not_found_or_invalid() throws Exception {
        Cookie session = connecter();
        UUID inconnu = UUID.randomUUID();
        signaler(visiteurs.nouveau(), Motif.SPAM);
        UUID ordinaire = jdbc.sql("SELECT id FROM signalement").query(UUID.class).single();

        appeler(get(ALERTES + "/" + ordinaire).cookie(session)).andExpect(status().isNotFound());
        appeler(get(CONTESTATIONS + "/" + inconnu).cookie(session)).andExpect(status().isNotFound());
        traiter(session, inconnu, true, true).andExpect(status().isNotFound());
        decider(session, inconnu, "ANNULEE").andExpect(status().isNotFound());
        appeler(csrf(post(ALERTES + "/" + inconnu + "/traitement"), session)
                .contentType(MediaType.APPLICATION_JSON).content("{}")).andExpect(status().isBadRequest());
    }

    @Test
    void should_alert_once_without_personal_data_and_retry_after_failure() throws Exception {
        signalerChantage();
        suspendreEtContester();
        clearInvocations(messages);
        doThrow(new DataAccessResourceFailureException("panne")).when(messages).envoyerAlerte(anyString());
        assertThatThrownBy(alertes::notifier).isInstanceOf(DataAccessResourceFailureException.class);

        doNothing().when(messages).envoyerAlerte(anyString());
        clearInvocations(messages);
        alertes.notifier();
        alertes.notifier();

        ArgumentCaptor<String> texte = ArgumentCaptor.forClass(String.class);
        verify(messages).envoyerAlerte(texte.capture());
        verify(messages, never()).envoyerEnPrive(anyString());
        assertThat(texte.getValue()).contains("Chantage", "Harcèlement", "bannie jusqu'au", "Contestation")
                .doesNotContain(TEXTE_CHAT, cible.toString(), "mineur");
    }

    private UUID signalerChantage() {
        UUID auteur = visiteurs.nouveau();
        UUID rencontre = visiteurs.rencontre(auteur, cible, Instant.now());
        conversations.ajouter(rencontre, new MessageChat(cible, TEXTE_CHAT, Instant.now()));
        return signaler.signaler(SignalerCommand.parPersonne(auteur, rencontre, Motif.CHANTAGE)).id();
    }

    private void signaler(UUID auteur, Motif motif) {
        signaler.signaler(SignalerCommand.parPersonne(auteur, visiteurs.rencontre(auteur, cible, Instant.now()), motif));
    }

    private UUID suspendreEtContester() {
        for (int i = 0; i < 3; i++) {
            signaler(visiteurs.fiable(), Motif.HARCELEMENT);
        }
        UUID sanction = sanctions.consulter(cible).orElseThrow().sanction().id();
        sanctions.contester(new ContesterCommand(cible, sanction, "Je n'ai rien fait"));
        return jdbc.sql("SELECT id FROM contestation WHERE sanction_id = ?")
                .param(sanction).query(UUID.class).single();
    }

    private boolean gele(UUID alerte) {
        return jdbc.sql("SELECT gel FROM signalement WHERE id = ?").param(alerte).query(Boolean.class).single();
    }

    private List<String> journal(UUID cibleId) {
        return jdbc.sql("SELECT action FROM journal_admin WHERE cible_id = ? ORDER BY id")
                .param(cibleId).query(String.class).list();
    }

    private Cookie connecter() throws Exception {
        UUID demande = demander();
        return confirmer(demande, codeRecu()).andExpect(status().isNoContent())
                .andReturn().getResponse().getCookie(CookieAdmin.NOM);
    }

    private UUID demander() throws Exception {
        String corps = demanderAvec(MOT_DE_PASSE).andExpect(status().isAccepted())
                .andReturn().getResponse().getContentAsString();
        return UUID.fromString(JsonPath.read(corps, "$.demandeId"));
    }

    private ResultActions demanderAvec(String motDePasse) throws Exception {
        return appeler(post(CONNEXIONS).contentType(MediaType.APPLICATION_JSON)
                .content("{\"motDePasse\": \"%s\"}".formatted(motDePasse)));
    }

    private ResultActions confirmer(UUID demande, String code) throws Exception {
        return appeler(post(CODES).contentType(MediaType.APPLICATION_JSON)
                .content("{\"demandeId\": \"%s\", \"code\": \"%s\"}".formatted(demande, code)));
    }

    private String codeRecu() {
        ArgumentCaptor<String> texte = ArgumentCaptor.forClass(String.class);
        verify(messages, atLeastOnce()).envoyerEnPrive(texte.capture());
        Matcher code = SIX_CHIFFRES.matcher(texte.getValue());
        assertThat(code.find()).isTrue();
        verify(messages, never()).envoyerAlerte(contains(code.group()));
        return code.group();
    }

    private ResultActions traiter(Cookie session, UUID alerte, boolean suspendre, boolean conserver) throws Exception {
        return appeler(csrf(post(ALERTES + "/" + alerte + "/traitement"), session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"note\": \"vu\", \"suspendre\": %s, \"conserver\": %s}".formatted(suspendre, conserver)));
    }

    private ResultActions decider(Cookie session, UUID contestation, String decision) throws Exception {
        return appeler(csrf(post(CONTESTATIONS + "/" + contestation + "/decision"), session)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"decision\": \"%s\", \"note\": \"vu\"}".formatted(decision)));
    }

    private static MockHttpServletRequestBuilder csrf(MockHttpServletRequestBuilder requete, Cookie session) {
        return requete.cookie(session, new Cookie("XSRF-TOKEN", "jeton")).header("X-XSRF-TOKEN", "jeton");
    }

    /** Comme le navigateur de l'administrateur : depuis le port autorisé. */
    private ResultActions appeler(MockHttpServletRequestBuilder requete) throws Exception {
        return mockMvc.perform(requete.header(HttpHeaders.ORIGIN, "http://localhost:7943"));
    }
}
