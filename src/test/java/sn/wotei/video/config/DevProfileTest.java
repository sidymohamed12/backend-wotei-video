package sn.wotei.video.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import sn.wotei.video.support.TestContainers;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Sans profil explicite, l'application démarre en dev. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestContainers.class)
class DevProfileTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void should_redirect_root_to_swagger() throws Exception {
        mockMvc.perform(get("/")).andExpect(status().is3xxRedirection());
    }

    @Test
    void should_describe_api_with_bearer_authentication() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bearerAuth.scheme").value("bearer"));
    }

    @Test
    void should_document_every_operation() throws Exception {
        String json = mockMvc.perform(get("/v3/api-docs")).andReturn().getResponse().getContentAsString();

        List<JsonNode> operations = JsonMapper.builder().build().readTree(json).path("paths").values().stream()
                .flatMap(chemin -> chemin.values().stream())
                .toList();

        assertThat(operations).isNotEmpty().allSatisfy(operation -> {
            assertThat(operation.path("summary").asString("")).isNotBlank();
            assertThat(operation.path("description").asString("")).isNotBlank();
            assertThat(operation.path("responses").propertyNames())
                    .anyMatch(statut -> statut.startsWith("2"))
                    .anyMatch(statut -> statut.startsWith("4"));
        });
    }

    @Test
    void should_refuse_writes_on_documentation() throws Exception {
        mockMvc.perform(post("/")).andExpect(status().isForbidden());
    }
}
