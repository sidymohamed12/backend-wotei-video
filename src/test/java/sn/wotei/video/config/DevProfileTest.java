package sn.wotei.video.config;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import sn.wotei.video.support.TestContainers;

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
    void should_refuse_writes_on_documentation() throws Exception {
        mockMvc.perform(post("/")).andExpect(status().isForbidden());
    }
}
