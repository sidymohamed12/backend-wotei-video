package sn.wotei.video.acces.infrastructure.web;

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
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import sn.wotei.video.acces.infrastructure.security.CookieVisiteur;
import sn.wotei.video.support.IntegrationTest;
import sn.wotei.video.support.ProbeController;

@IntegrationTest
class AccesControllerTest {

    private static final String ACCES = "/api/v1/acces";
    private static final String VISITEURS = ACCES + "/visiteurs";
    private static final String PRET = "$.pret";
    private static final String CODE = "$.code";
    private static final String CSRF = "XSRF-TOKEN";
    private static final String VALIDE = """
            {"reglesVersion": "2026-12", "majeurDeclare": true, "pays": "SN"}""";

    @Autowired
    private MockMvc mockMvc;

    @Test
    void should_describe_entry_conditions_to_a_stranger() throws Exception {
        mockMvc.perform(get(ACCES))
                .andExpect(status().isOk())
                .andExpect(jsonPath(PRET).value(false))
                .andExpect(jsonPath("$.reglesVersion").value("2026-12"))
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
        "{\"reglesVersion\":\"2026-12\",\"majeurDeclare\":false,\"pays\":\"SN\"} | 422 | MAJORITE_REQUISE",
        "{\"reglesVersion\":\"2020-01\",\"majeurDeclare\":true,\"pays\":\"SN\"}  | 422 | REGLES_PERIMEES",
        "{\"reglesVersion\":\"2026-12\",\"majeurDeclare\":true,\"pays\":\"FR\"}  | 422 | PAYS_FERME",
        "{\"reglesVersion\":\"2026-12\",\"majeurDeclare\":true,\"pays\":\"sn\"}  | 400 | REQUETE_INVALIDE",
        "{\"reglesVersion\":\"2026-12\",\"pays\":\"SN\"}                         | 400 | REQUETE_INVALIDE"
    })
    void should_refuse_entry_without_cookie(String corps, int statut, String code) throws Exception {
        mockMvc.perform(demande(corps))
                .andExpect(status().is(statut))
                .andExpect(jsonPath(CODE).value(code))
                .andExpect(cookie().doesNotExist(CookieVisiteur.NOM));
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
