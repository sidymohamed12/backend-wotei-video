package sn.jokko.config;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.net.URI;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import sn.jokko.acces.infrastructure.security.CookieVisiteur;
import sn.jokko.support.IntegrationTest;
import sn.jokko.support.ProbeController;

@IntegrationTest
class SecurityConfigTest {

    private static final String FRONT_ORIGIN = "https://front.test";
    private static final String FOREIGN_ORIGIN = "https://mechant.test";
    private static final String USER = "visiteur";
    private static final String FETCH_MODE = "Sec-Fetch-Mode";
    private static final String FETCH_SITE = "Sec-Fetch-Site";
    private static final String CSRF_VALUE = "jeton-csrf";
    private static final String ADMIN_ORIGIN = "http://localhost:7943";
    private static final String ADMIN = "/api/v1/admin/alertes";
    private static final String CODE = "$.code";

    @Autowired
    private MockMvc mockMvc;

    @ParameterizedTest
    @ValueSource(strings = {"/actuator/health/liveness", "/actuator/health/readiness"})
    void should_expose_probes_without_authentication(String path) throws Exception {
        mockMvc.perform(get(path)).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {
        "/actuator", "/actuator/health", "/actuator/info", "/actuator/env", "/", "/v3/api-docs",
        "/swagger-ui/index.html", "/inconnu"
    })
    void should_refuse_everything_outside_api_even_when_authenticated(String path) throws Exception {
        mockMvc.perform(get(path).with(user(USER)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath(CODE).value("ACCES_REFUSE"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void should_return_401_problem_when_api_is_called_anonymously() throws Exception {
        mockMvc.perform(get(ProbeController.PATH))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.CONTENT_TYPE, containsString("application/problem+json")))
                .andExpect(jsonPath(CODE).value("NON_AUTHENTIFIE"))
                .andExpect(jsonPath("$.requestId").isNotEmpty());
    }

    @Test
    void should_answer_with_security_headers_when_authenticated() throws Exception {
        mockMvc.perform(get(ProbeController.PATH).with(user(USER)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy", containsString("default-src 'none'")))
                .andExpect(header().string("Referrer-Policy", "no-referrer"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"navigate", "no-cors"})
    void should_block_direct_browser_navigation(String mode) throws Exception {
        mockMvc.perform(get(ProbeController.PATH).with(user(USER)).header(FETCH_MODE, mode))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath(CODE).value("NAVIGATION_DIRECTE_REFUSEE"));
    }

    @Test
    void should_accept_fetch_from_front() throws Exception {
        mockMvc.perform(get(ProbeController.PATH).with(user(USER)).header(FETCH_MODE, "cors"))
                .andExpect(status().isOk());
    }

    @Test
    void should_accept_preflight_when_origin_is_allowed() throws Exception {
        mockMvc.perform(preflight(FRONT_ORIGIN))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, FRONT_ORIGIN))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
    }

    @Test
    void should_refuse_preflight_when_origin_is_unknown() throws Exception {
        mockMvc.perform(preflight(FOREIGN_ORIGIN))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    @ParameterizedTest
    @ValueSource(strings = {"cross-site", "same-site", "none"})
    void should_refuse_write_when_fetch_site_is_not_same_origin(String site) throws Exception {
        mockMvc.perform(write().header(FETCH_SITE, site))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath(CODE).value("ORIGINE_REFUSEE"));
    }

    @Test
    void should_accept_write_when_no_auth_cookie_is_sent() throws Exception {
        mockMvc.perform(write().header(HttpHeaders.ORIGIN, FRONT_ORIGIN)).andExpect(status().isOk());
    }

    @Test
    void should_refuse_write_when_auth_cookie_has_no_csrf_token() throws Exception {
        mockMvc.perform(write().cookie(authCookie()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath(CODE).value("ACCES_REFUSE"));
    }

    @Test
    void should_accept_write_when_auth_cookie_has_matching_csrf_token() throws Exception {
        mockMvc.perform(write()
                        .cookie(authCookie(), new Cookie("XSRF-TOKEN", CSRF_VALUE))
                        .header("X-XSRF-TOKEN", CSRF_VALUE))
                .andExpect(status().isOk());
    }

    @Test
    void should_accept_admin_only_from_local_port() throws Exception {
        mockMvc.perform(get(ADMIN).header(HttpHeaders.ORIGIN, ADMIN_ORIGIN))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, ADMIN_ORIGIN));
    }

    @ParameterizedTest
    @ValueSource(strings = {FRONT_ORIGIN, "http://localhost:4200", "https://localhost:7943", "http://127.0.0.1:7943"})
    void should_refuse_admin_from_any_other_origin(String origin) throws Exception {
        mockMvc.perform(get(ADMIN).header(HttpHeaders.ORIGIN, origin))
                .andExpect(status().isForbidden())
                .andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
    }

    /** Une lecture depuis le site public n'envoie pas d'origine : elle est refusée aussi. */
    @ParameterizedTest
    @ValueSource(strings = {ADMIN, "/api/v1/%61dmin/alertes"})
    void should_refuse_admin_when_origin_is_missing(String path) throws Exception {
        mockMvc.perform(get(URI.create(path)).header(FETCH_SITE, "same-origin"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath(CODE).value("ORIGINE_REFUSEE"));
    }

    @Test
    void should_keep_public_api_closed_to_admin_port() throws Exception {
        mockMvc.perform(preflight(ADMIN_ORIGIN)).andExpect(status().isForbidden());
    }

    private static Cookie authCookie() {
        return new Cookie(CookieVisiteur.NOM, "valeur");
    }

    private static MockHttpServletRequestBuilder write() {
        return post(ProbeController.PATH)
                .with(user(USER))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nom\":\"Awa\"}");
    }

    private static MockHttpServletRequestBuilder preflight(String origin) {
        return options(ProbeController.PATH)
                .header(HttpHeaders.ORIGIN, origin)
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "POST");
    }
}
