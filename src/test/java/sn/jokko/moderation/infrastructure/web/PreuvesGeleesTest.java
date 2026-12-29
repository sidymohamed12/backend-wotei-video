package sn.jokko.moderation.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import sn.jokko.administration.domain.port.out.SessionsAdminPort;
import sn.jokko.administration.infrastructure.security.CookieAdmin;
import sn.jokko.moderation.infrastructure.scheduling.PurgeModeration;
import sn.jokko.moderation.infrastructure.scheduling.RappelPreuvesTask;
import sn.jokko.shared.domain.port.out.MessageAdminPort;
import sn.jokko.support.IntegrationTest;

@IntegrationTest
class PreuvesGeleesTest {

    private static final String PREUVES = "/api/v1/admin/preuves-gelees";
    private static final String ADMIN = "http://localhost:7943";
    private static final String SESSION = "session-de-test";
    private static final String XSRF = "jeton-de-test";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private SessionsAdminPort sessions;

    @Autowired
    private RappelPreuvesTask rappel;

    @Autowired
    private PurgeModeration purge;

    @MockitoBean
    private MessageAdminPort messages;

    @BeforeEach
    void setUp() {
        for (String table : List.of("contestation", "sanction", "signalement", "journal_admin")) {
            jdbc.sql("DELETE FROM " + table).update();
        }
        sessions.ouvrir(SESSION);
    }

    @Test
    void should_list_frozen_evidence_closest_deadline_first() throws Exception {
        preuve(10, 5);
        UUID urgente = preuve(800, 720);
        UUID jamaisTraitee = preuve(725, null);

        mockMvc.perform(get(PREUVES).header(HttpHeaders.ORIGIN, ADMIN)).andExpect(status().isUnauthorized());
        mockMvc.perform(get(PREUVES).header(HttpHeaders.ORIGIN, ADMIN).cookie(session()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.elements[0].id").value(jamaisTraitee.toString()))
                .andExpect(jsonPath("$.elements[0].traitee").value(false))
                .andExpect(jsonPath("$.elements[1].id").value(urgente.toString()))
                .andExpect(jsonPath("$.elements[1].aRevoirLe").value(startsWith(
                        dans(10).toLocalDate().toString())));
    }

    @Test
    void should_remind_from_one_month_before_deadline_until_decision() throws Exception {
        preuve(690, 690);
        rappel.rappeler();
        verify(messages, never()).envoyerAlerte(anyString());

        UUID proche = preuve(800, 705);
        rappel.rappeler();

        ArgumentCaptor<String> texte = ArgumentCaptor.forClass(String.class);
        verify(messages).envoyerAlerte(texte.capture());
        assertThat(texte.getValue()).contains("réexaminer : 1").doesNotContain(proche.toString());

        reexaminer(proche, true).andExpect(status().isNoContent());
        clearInvocations(messages);
        rappel.rappeler();
        verify(messages, never()).envoyerAlerte(anyString());
        assertThat(journal(proche)).containsExactly("PREUVE_GARDEE");
    }

    @Test
    void should_release_evidence_to_automatic_deletion() throws Exception {
        UUID preuve = preuve(800, 720);
        purge.purger();
        assertThat(existe(preuve)).isTrue();

        reexaminer(preuve, false).andExpect(status().isNoContent());
        reexaminer(preuve, false)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("DEJA_TRAITE"));
        purge.purger();

        assertThat(existe(preuve)).isFalse();
        assertThat(journal(preuve)).containsExactly("PREUVE_LIBEREE");
    }

    @Test
    void should_ask_to_handle_alert_first() throws Exception {
        UUID ouverte = preuve(800, null);

        reexaminer(ouverte, false)
                .andExpect(status().isConflict()).andExpect(jsonPath("$.code").value("ALERTE_A_TRAITER"));
        reexaminer(UUID.randomUUID(), false).andExpect(status().isNotFound());

        assertThat(jdbc.sql("SELECT gel FROM signalement WHERE id = ?").param(ouverte).query(Boolean.class).single())
                .isTrue();
    }

    private UUID preuve(int creeeDepuis, Integer traiteeDepuis) {
        UUID id = UUID.randomUUID();
        jdbc.sql("""
                        INSERT INTO signalement
                            (id, rencontre_id, auteur_id, cible_id, motif, auteur_fiable, gel, cree_le, traite_le, notifie_le)
                        VALUES (?, ?, ?, ?, 'CHANTAGE', true, true, ?, ?, now())""")
                .params(id, UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), dans(-creeeDepuis),
                        traiteeDepuis == null ? null : dans(-traiteeDepuis))
                .update();
        return id;
    }

    private ResultActions reexaminer(UUID id, boolean conserver) throws Exception {
        return mockMvc.perform(post(PREUVES + "/" + id + "/reexamen")
                .header(HttpHeaders.ORIGIN, ADMIN)
                .cookie(session(), new Cookie("XSRF-TOKEN", XSRF))
                .header("X-XSRF-TOKEN", XSRF)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"note\": \"Vu\", \"conserver\": %s}".formatted(conserver)));
    }

    private static Cookie session() {
        return new Cookie(CookieAdmin.NOM, SESSION);
    }

    private boolean existe(UUID id) {
        return jdbc.sql("SELECT count(*) FROM signalement WHERE id = ?").param(id).query(Integer.class).single() == 1;
    }

    private List<String> journal(UUID id) {
        return jdbc.sql("SELECT action FROM journal_admin WHERE cible_id = ? ORDER BY id")
                .param(id).query(String.class).list();
    }

    private static OffsetDateTime dans(int jours) {
        return Instant.now().atOffset(ZoneOffset.UTC).plusDays(jours);
    }
}
