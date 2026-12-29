package sn.jokko.administration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import sn.jokko.acces.infrastructure.security.CookieVisiteur;
import sn.jokko.administration.domain.port.out.SessionsAdminPort;
import sn.jokko.administration.infrastructure.security.CookieAdmin;
import sn.jokko.moderation.domain.command.ContesterCommand;
import sn.jokko.moderation.domain.command.SignalerCommand;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.port.in.SanctionPersonnelleUseCase;
import sn.jokko.moderation.domain.port.in.SignalerUseCase;
import sn.jokko.rencontre.domain.port.out.ConversationPort;
import sn.jokko.shared.domain.model.MessageChat;
import sn.jokko.shared.domain.port.out.SuspensionPort;
import sn.jokko.support.IntegrationTest;
import sn.jokko.support.Visiteurs;

@IntegrationTest
class AdministrationCompleteTest {

    private static final String ADMIN = "/api/v1/admin";
    private static final String SIGNALEMENTS = ADMIN + "/signalements";
    private static final String BANNISSEMENTS = ADMIN + "/bannissements";
    private static final String INVITATIONS = ADMIN + "/invitations";
    private static final String STATISTIQUES = ADMIN + "/statistiques";
    private static final String JOURNAL = ADMIN + "/journal";
    private static final String CODE = "$.code";
    private static final String TOTAL = "$.total";
    private static final String SESSION = "session-de-test";
    private static final String INSULTE = "une insulte";
    private static final String INVITATION = """
            {"note": "Amis", "utilisationsMax": %d, "jours": 7}""";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private SessionsAdminPort sessions;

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

    private Visiteurs visiteurs;
    private UUID cible;

    @BeforeEach
    void setUp() {
        for (String table : List.of("contestation", "sanction", "signalement", "journal_admin", "invitation")) {
            jdbc.sql("DELETE FROM " + table).update();
        }
        visiteurs = new Visiteurs(jdbc);
        cible = visiteurs.nouveau();
        sessions.ouvrir(SESSION);
    }

    @AfterEach
    void rouvrirLeSite() {
        jdbc.sql("UPDATE reglage_acces SET sur_invitation = FALSE").update();
    }

    @ParameterizedTest
    @ValueSource(strings = {SIGNALEMENTS, BANNISSEMENTS, INVITATIONS, STATISTIQUES, JOURNAL})
    void should_refuse_everyone_but_admin(String chemin) throws Exception {
        appeler(get(chemin)).andExpect(status().isUnauthorized());
        appeler(get(chemin).cookie(new Cookie(CookieVisiteur.NOM, cookies.creer(cible).getValue())))
                .andExpect(status().isForbidden());
        lire(chemin).andExpect(status().isOk());
    }

    @Test
    void should_refuse_writing_without_csrf_token() throws Exception {
        UUID signalement = signaler(Motif.SPAM);

        appeler(post(SIGNALEMENTS + "/" + signalement + "/bannissement").cookie(session())
                .contentType(MediaType.APPLICATION_JSON).content(bannissement(24))).andExpect(status().isForbidden());

        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();
    }

    @Test
    void should_list_reports_of_every_reason_without_chat() throws Exception {
        signaler(Motif.SPAM);
        UUID haine = signaler(Motif.HAINE);

        lire(SIGNALEMENTS)
                .andExpect(jsonPath(TOTAL).value(2))
                .andExpect(jsonPath("$.elements[0].id").value(haine.toString()))
                .andExpect(jsonPath("$.elements[0].recus").value(2))
                .andExpect(content().string(not(containsString(INSULTE))));
        lire(SIGNALEMENTS + "?motif=SPAM")
                .andExpect(jsonPath(TOTAL).value(1)).andExpect(jsonPath("$.elements[0].motif").value("SPAM"));
        lire(SIGNALEMENTS + "?page=1").andExpect(jsonPath("$.elements").isEmpty()).andExpect(jsonPath(TOTAL).value(2));
    }

    @ParameterizedTest
    @ValueSource(strings = {SIGNALEMENTS + "?page=-1", SIGNALEMENTS + "?motif=RIEN", STATISTIQUES + "?jours=31",
        STATISTIQUES + "?jours=0", JOURNAL + "?page=x"})
    void should_refuse_invalid_parameters(String chemin) throws Exception {
        lire(chemin).andExpect(status().isBadRequest()).andExpect(jsonPath(CODE).value("REQUETE_INVALIDE"));
    }

    @Test
    void should_show_chat_of_a_report_and_write_it_in_journal() throws Exception {
        UUID signalement = signaler(Motif.HARCELEMENT);

        lire(SIGNALEMENTS + "/" + signalement)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dossier.messages[0].texte").value(INSULTE));

        lire(JOURNAL)
                .andExpect(jsonPath("$.elements[0].action").value("SIGNALEMENT_LU"))
                .andExpect(jsonPath("$.elements[0].cibleId").value(signalement.toString()));
    }

    @Test
    void should_ban_reported_person_for_chosen_time_then_lift_it() throws Exception {
        UUID signalement = signaler(Motif.HARCELEMENT);

        String corps = bannir(signalement, 72).andExpect(status().isCreated())
                .andExpect(header().string(HttpHeaders.LOCATION, startsWith(BANNISSEMENTS)))
                .andReturn().getResponse().getContentAsString();
        String id = JsonPath.read(corps, "$.id");

        assertThat(suspensions.suspenduJusqua(cible).orElseThrow()).isBetween(
                Instant.now().plus(Duration.ofHours(71)), Instant.now().plus(Duration.ofHours(73)));
        bannir(signalement, 24).andExpect(status().isConflict()).andExpect(jsonPath(CODE).value("DEJA_BANNI"));
        lire(BANNISSEMENTS).andExpect(jsonPath("$.elements[0].parAdmin").value(true));
        lire(BANNISSEMENTS + "/" + id)
                .andExpect(jsonPath("$.note").value("vu"))
                .andExpect(jsonPath("$.dossiers.length()").value(1));

        lever(id).andExpect(status().isNoContent());
        lever(id).andExpect(status().isConflict()).andExpect(jsonPath(CODE).value("BANNISSEMENT_TERMINE"));

        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();
        lire(BANNISSEMENTS).andExpect(jsonPath(TOTAL).value(0));
        lire(BANNISSEMENTS + "?enCours=false").andExpect(jsonPath("$.elements[0].leveeLe").exists());
        assertThat(actions()).containsExactly("BANNISSEMENT_PRONONCE", "BANNISSEMENT_LU", "BANNISSEMENT_LEVE");
    }

    @Test
    void should_free_the_person_even_with_two_bans_running() throws Exception {
        UUID signalement = signaler(Motif.HARCELEMENT);
        bannir(signalement, 1).andExpect(status().isCreated());
        String id = JsonPath.read(bannir(signalement, 48).andReturn().getResponse().getContentAsString(), "$.id");

        lever(id).andExpect(status().isNoContent());

        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();
    }

    @Test
    void should_answer_open_contest_when_ban_is_lifted() throws Exception {
        String id = JsonPath.read(
                bannir(signaler(Motif.SPAM), 24).andReturn().getResponse().getContentAsString(), "$.id");
        sanctions.contester(new ContesterCommand(cible, UUID.fromString(id), "Une erreur"));
        lire(BANNISSEMENTS).andExpect(jsonPath("$.elements[0].contestee").value(true));

        lever(id).andExpect(status().isNoContent());

        lire(ADMIN + "/contestations").andExpect(jsonPath("$").isEmpty());
        lire(ADMIN + "/contestations?ouvertes=false").andExpect(jsonPath("$[0].decision").value("ANNULEE"));
    }

    @Test
    void should_ban_once_when_clicked_twice() throws Exception {
        UUID signalement = signaler(Motif.HAINE);

        assertThat(ensemble(() -> bannir(signalement, 24).andReturn().getResponse().getStatus()))
                .containsOnlyOnce(201);

        lire(BANNISSEMENTS).andExpect(jsonPath(TOTAL).value(1));
    }

    @Test
    void should_answer_not_found_or_invalid() throws Exception {
        String inconnu = UUID.randomUUID().toString();

        lire(SIGNALEMENTS + "/" + inconnu).andExpect(status().isNotFound());
        lire(BANNISSEMENTS + "/" + inconnu).andExpect(status().isNotFound());
        bannir(UUID.fromString(inconnu), 24).andExpect(status().isNotFound());
        lever(inconnu).andExpect(status().isNotFound());
        ecrire(delete(INVITATIONS + "/" + inconnu), "").andExpect(status().isNotFound());
        bannir(signaler(Motif.SPAM), 2161).andExpect(status().isBadRequest());
        bannir(signaler(Motif.SPAM), 0).andExpect(status().isBadRequest());
    }

    @Test
    void should_count_activity_of_today() throws Exception {
        signaler(Motif.SPAM);

        lire(STATISTIQUES + "?jours=7")
                .andExpect(jsonPath("$.jours.length()").value(7))
                .andExpect(jsonPath("$.jours[6].signalements").value(1))
                .andExpect(jsonPath("$.jours[0].signalements").value(0))
                .andExpect(jsonPath("$.motifs[0].motif").value("SPAM"))
                .andExpect(jsonPath("$.pays[*].code").value(hasItem("SN")))
                .andExpect(jsonPath("$.situation.bannissementsEnCours").value(0));
    }

    @Test
    void should_let_in_only_invited_people_when_site_is_reserved() throws Exception {
        reserver(true).andExpect(status().isNoContent());
        String code = creerInvitation(1);

        entrer(null).andExpect(status().isForbidden()).andExpect(jsonPath(CODE).value("INVITATION_INVALIDE"));
        entrer("JOKKO-FAUX").andExpect(status().isForbidden());
        entrer(" " + code.toLowerCase(Locale.ROOT)).andExpect(status().isNoContent());
        entrer(code).andExpect(status().isForbidden());
        lire(INVITATIONS)
                .andExpect(jsonPath("$.surInvitation").value(true))
                .andExpect(jsonPath("$.invitations[0].utilisations").value(1))
                .andExpect(content().string(not(containsString(code))));

        reserver(false).andExpect(status().isNoContent());
        entrer(null).andExpect(status().isNoContent());
    }

    @Test
    void should_refuse_revoked_or_expired_code() throws Exception {
        reserver(true);
        String retire = creerInvitation(5);
        String id = jdbc.sql("SELECT id FROM invitation").query(UUID.class).single().toString();
        ecrire(delete(INVITATIONS + "/" + id), "").andExpect(status().isNoContent());
        entrer(retire).andExpect(status().isForbidden());

        String expire = creerInvitation(5);
        jdbc.sql("UPDATE invitation SET cree_le = now() - INTERVAL '2 days', expire_le = now() - INTERVAL '1 day'")
                .update();
        entrer(expire).andExpect(status().isForbidden());
    }

    @Test
    void should_never_use_a_code_more_than_allowed() throws Exception {
        reserver(true);
        String code = creerInvitation(1);

        assertThat(ensemble(() -> entrer(code).andReturn().getResponse().getStatus())).containsOnlyOnce(204);
    }

    private static List<Integer> ensemble(Callable<Integer> envoi) throws Exception {
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Integer>> envois = Stream.generate(() -> executor.submit(envoi)).limit(4).toList();
            List<Integer> statuts = new ArrayList<>();
            for (Future<Integer> resultat : envois) {
                statuts.add(resultat.get());
            }
            return statuts;
        }
    }

    private UUID signaler(Motif motif) {
        UUID auteur = visiteurs.nouveau();
        UUID rencontre = visiteurs.rencontre(auteur, cible, Instant.now());
        conversations.ajouter(rencontre, new MessageChat(cible, INSULTE, Instant.now()));
        return signaler.signaler(SignalerCommand.parPersonne(auteur, rencontre, motif)).id();
    }

    private ResultActions bannir(UUID signalement, int heures) throws Exception {
        return ecrire(post(SIGNALEMENTS + "/" + signalement + "/bannissement"), bannissement(heures));
    }

    private static String bannissement(int heures) {
        return "{\"heures\": %d, \"note\": \"vu\"}".formatted(heures);
    }

    private ResultActions lever(String id) throws Exception {
        return ecrire(post(BANNISSEMENTS + "/" + id + "/levee"), "{\"note\": \"erreur\"}");
    }

    private ResultActions reserver(boolean surInvitation) throws Exception {
        return ecrire(put(INVITATIONS + "/reglage"), "{\"surInvitation\": %s}".formatted(surInvitation));
    }

    private String creerInvitation(int utilisations) throws Exception {
        return JsonPath.read(ecrire(post(INVITATIONS), INVITATION.formatted(utilisations))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), CODE);
    }

    private ResultActions entrer(String code) throws Exception {
        String invitation = code == null ? "null" : "\"" + code + "\"";
        return mockMvc.perform(post("/api/v1/acces/visiteurs").contentType(MediaType.APPLICATION_JSON).content("""
                {"reglesVersion": "2026-12-29", "majeurDeclare": true, "codeInvitation": %s}""".formatted(invitation)));
    }

    private List<String> actions() {
        return jdbc.sql("SELECT action FROM journal_admin ORDER BY id").query(String.class).list();
    }

    private ResultActions lire(String chemin) throws Exception {
        return appeler(get(chemin).cookie(session()));
    }

    private ResultActions ecrire(MockHttpServletRequestBuilder requete, String corps) throws Exception {
        return appeler(requete.cookie(session(), new Cookie("XSRF-TOKEN", "jeton"))
                .header("X-XSRF-TOKEN", "jeton").contentType(MediaType.APPLICATION_JSON).content(corps));
    }

    private static Cookie session() {
        return new Cookie(CookieAdmin.NOM, SESSION);
    }

    /** Comme le navigateur de l'administrateur : depuis le port autorisé. */
    private ResultActions appeler(MockHttpServletRequestBuilder requete) throws Exception {
        return mockMvc.perform(requete.header(HttpHeaders.ORIGIN, "http://localhost:7943"));
    }
}
