package sn.jokko.acces.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import sn.jokko.acces.infrastructure.security.CookieVisiteur;
import sn.jokko.support.IntegrationTest;
import sn.jokko.support.ProbeController;

@IntegrationTest
class AccesControllerTest {

    private static final String ACCES = "/api/v1/acces";
    private static final String VISITEURS = ACCES + "/visiteurs";
    private static final String PRET = "$.pret";
    private static final String CODE = "$.code";
    private static final String CSRF = "XSRF-TOKEN";
    private static final String VALIDE = """
            {"reglesVersion": "2026-12-29", "majeurDeclare": true}""";

    /** Connue de la base d'essai, src/test/resources/pays-ip. */
    private static final String ADRESSE_FRANCE = "203.0.113.42";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    @Test
    void should_describe_entry_conditions_to_a_stranger() throws Exception {
        mockMvc.perform(get(ACCES))
                .andExpect(status().isOk())
                .andExpect(jsonPath(PRET).value(false))
                .andExpect(jsonPath("$.reglesVersion").value("2026-12-29"))
                .andExpect(jsonPath("$.surInvitation").value(false))
                .andExpect(cookie().exists(CSRF))
                .andExpect(cookie().doesNotExist(CookieVisiteur.NOM));
    }

    @Test
    void should_recognise_visitor_on_next_visit() throws Exception {
        Cookie visiteur = entrer();

        assertThat(visiteur.isHttpOnly()).isTrue();
        assertThat(visiteur.getSecure()).isTrue();
        assertThat(visiteur.getAttribute("SameSite")).isEqualTo("Strict");
        mockMvc.perform(get(ACCES).cookie(visiteur))
                .andExpect(jsonPath(PRET).value(true))
                .andExpect(cookie().value(CookieVisiteur.NOM, visiteur.getValue()));
        mockMvc.perform(get(ProbeController.PATH).cookie(visiteur)).andExpect(status().isOk());
    }

    @Test
    void should_ignore_forged_cookie() throws Exception {
        String vrai = entrer().getValue();
        String autreId = "00000000-0000-4000-8000-000000000000" + vrai.substring(36);

        for (String valeur : new String[] {autreId, vrai.substring(0, 37), vrai + "x", "x", ""}) {
            mockMvc.perform(get(ProbeController.PATH).cookie(new Cookie(CookieVisiteur.NOM, valeur)))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Test
    void should_keep_same_visitor_when_entering_again_with_csrf_token() throws Exception {
        Cookie visiteur = entrer();

        mockMvc.perform(demande(VALIDE).cookie(visiteur)).andExpect(status().isForbidden());
        mockMvc.perform(demande(VALIDE).cookie(visiteur, new Cookie(CSRF, "jeton")).header("X-XSRF-TOKEN", "jeton"))
                .andExpect(status().isNoContent())
                .andExpect(cookie().value(CookieVisiteur.NOM, visiteur.getValue()));
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
        "{\"reglesVersion\":\"2026-12-29\",\"majeurDeclare\":false} | 422 | MAJORITE_REQUISE",
        "{\"reglesVersion\":\"2020-01\",\"majeurDeclare\":true}  | 422 | REGLES_PERIMEES",
        "{\"reglesVersion\":\"2026-12-29\"}                         | 400 | REQUETE_INVALIDE"
    })
    void should_refuse_entry_without_cookie(String corps, int statut, String code) throws Exception {
        mockMvc.perform(demande(corps))
                .andExpect(status().is(statut))
                .andExpect(jsonPath(CODE).value(code))
                .andExpect(cookie().doesNotExist(CookieVisiteur.NOM));
    }

    @Test
    void should_deduce_country_from_ip_address() throws Exception {
        mockMvc.perform(get(ACCES).with(depuis(ADRESSE_FRANCE))).andExpect(jsonPath("$.pays").value("FR"));
        mockMvc.perform(get(ACCES)).andExpect(jsonPath("$.pays").value("SN"));
    }

    @Test
    void should_refuse_entry_from_closed_country() throws Exception {
        ouvrir("FR", false);
        try {
            // Un pays envoyé par le navigateur est ignoré.
            mockMvc.perform(demande(VALIDE.replace("}", ", \"pays\": \"SN\"}")).with(depuis(ADRESSE_FRANCE)))
                    .andExpect(status().is(422))
                    .andExpect(jsonPath(CODE).value("PAYS_FERME"));
        } finally {
            ouvrir("FR", true);
        }
    }

    private void ouvrir(String pays, boolean actif) {
        jdbc.sql("UPDATE politique_pays SET actif = ? WHERE code = ?").params(actif, pays).update();
    }

    private static RequestPostProcessor depuis(String adresseIp) {
        return requete -> {
            requete.setRemoteAddr(adresseIp);
            return requete;
        };
    }

    private Cookie entrer() throws Exception {
        return mockMvc.perform(demande(VALIDE))
                .andExpect(status().isNoContent())
                .andReturn().getResponse().getCookie(CookieVisiteur.NOM);
    }

    private static MockHttpServletRequestBuilder demande(String corps) {
        return post(VISITEURS).contentType(MediaType.APPLICATION_JSON).content(corps);
    }
}
