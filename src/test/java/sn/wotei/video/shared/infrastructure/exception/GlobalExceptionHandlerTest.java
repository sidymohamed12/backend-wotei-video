package sn.wotei.video.shared.infrastructure.exception;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import sn.wotei.video.support.IntegrationTest;
import sn.wotei.video.support.ProbeController;

@IntegrationTest
@WithMockUser
class GlobalExceptionHandlerTest {

    private static final String CODE = "$.code";
    private static final String INVALID_REQUEST = "REQUETE_INVALIDE";

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @CsvSource({
        "introuvable, 404, TEST_INTROUVABLE",
        "conflit, 409, TEST_CONFLIT",
        "regle, 422, TEST_REGLE",
        "interdit, 403, TEST_INTERDIT",
        "acces, 403, ACCES_REFUSE",
        "version, 409, MODIFICATION_CONCURRENTE",
        "doublon, 409, DOUBLON",
        "unique, 409, DOUBLON",
        "non-nul, 500, ERREUR_INTERNE",
        "base, 503, SERVICE_INDISPONIBLE",
        "autre, 500, ERREUR_INTERNE"
    })
    void should_translate_exception_without_leaking_details(String type, int status, String code) throws Exception {
        mockMvc.perform(get(ProbeController.PATH + "/erreurs/" + type))
                .andExpect(status().is(status))
                .andExpect(jsonPath(CODE).value(code))
                .andExpect(jsonPath("$.requestId").isNotEmpty())
                .andExpect(content().string(not(containsString(ProbeController.TECHNICAL_DETAIL))));
    }

    @Test
    void should_list_invalid_fields() throws Exception {
        mockMvc.perform(post(ProbeController.PATH).contentType(MediaType.APPLICATION_JSON).content("{\"nom\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(CODE).value(INVALID_REQUEST))
                .andExpect(jsonPath("$.erreurs[0].champ").value("nom"));
    }

    @Test
    void should_return_400_when_json_is_malformed() throws Exception {
        mockMvc.perform(post(ProbeController.PATH).contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath(CODE).value(INVALID_REQUEST));
    }

    @Test
    void should_return_404_when_route_is_unknown() throws Exception {
        mockMvc.perform(get("/api/v1/inconnu"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath(CODE).value("RESSOURCE_INTROUVABLE"));
    }
}
