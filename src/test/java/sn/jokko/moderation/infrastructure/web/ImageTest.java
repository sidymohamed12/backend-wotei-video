package sn.jokko.moderation.infrastructure.web;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.servlet.http.Cookie;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import sn.jokko.acces.infrastructure.security.CookieVisiteur;
import sn.jokko.moderation.domain.command.AnalyserImageCommand;
import sn.jokko.moderation.domain.command.SignalerCommand;
import sn.jokko.moderation.domain.model.Motif;
import sn.jokko.moderation.domain.port.in.SignalerUseCase;
import sn.jokko.moderation.domain.port.out.ClassifieurImagePort;
import sn.jokko.shared.domain.exception.IndisponibleException;
import sn.jokko.shared.domain.port.out.SuspensionPort;
import sn.jokko.support.IntegrationTest;
import sn.jokko.support.Visiteurs;

@IntegrationTest
class ImageTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0};
    private static final String VERDICT = "$.verdict";
    private static final String CODE = "$.code";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcClient jdbc;

    @Autowired
    private CookieVisiteur cookies;

    @Autowired
    private SuspensionPort suspensions;

    @Autowired
    private SignalerUseCase signaler;

    @MockitoBean
    private ClassifieurImagePort classifieur;

    private Visiteurs visiteurs;
    private UUID auteur;
    private UUID cible;
    private UUID rencontre;

    @BeforeEach
    void setUp() {
        visiteurs = new Visiteurs(jdbc);
        auteur = visiteurs.nouveau();
        cible = visiteurs.nouveau();
        rencontre = visiteurs.rencontre(auteur, cible, Instant.now());
    }

    @Test
    void should_let_safe_image_through_and_keep_doubtful_one_blurred() throws Exception {
        noter(0.2);
        envoyer(auteur, rencontre, JPEG).andExpect(status().isOk()).andExpect(jsonPath(VERDICT).value("SURE"));
        noter(0.4);
        envoyer(auteur, rencontre, JPEG).andExpect(jsonPath(VERDICT).value("DOUTEUSE"));

        assertThat(notes()).isZero();
    }

    @Test
    void should_report_once_but_not_suspend_when_only_one_person_saw_it() throws Exception {
        noter(0.97);
        UUID fiable = visiteurs.fiable();
        UUID vue = visiteurs.rencontre(fiable, cible, Instant.now());

        envoyer(fiable, vue, JPEG).andExpect(jsonPath(VERDICT).value("NUDITE"));
        envoyer(fiable, vue, JPEG).andExpect(jsonPath(VERDICT).value("NUDITE"));

        assertThat(notes()).isEqualTo(1);
        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();
    }

    @Test
    void should_suspend_when_two_reliable_people_saw_it() throws Exception {
        noter(0.97);
        for (int i = 0; i < 2; i++) {
            UUID fiable = visiteurs.fiable();
            envoyer(fiable, visiteurs.rencontre(fiable, cible, Instant.now()), JPEG).andExpect(status().isOk());
        }

        assertThat(suspensions.suspenduJusqua(cible)).isPresent();
    }

    @Test
    void should_need_as_many_images_as_reports_when_people_are_unknown() throws Exception {
        noter(0.99);
        for (int i = 0; i < 2; i++) {
            UUID inconnu = visiteurs.nouveau();
            envoyer(inconnu, visiteurs.rencontre(inconnu, cible, Instant.now()), JPEG).andExpect(status().isOk());
        }

        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();
    }

    @Test
    void should_punish_nobody_when_analysis_is_down() throws Exception {
        when(classifieur.noterNudite(any())).thenThrow(new IndisponibleException("panne"));

        envoyer(auteur, rencontre, JPEG).andExpect(status().isServiceUnavailable());

        assertThat(notes()).isZero();
    }

    @Test
    void should_refuse_bad_image_before_analysis() throws Exception {
        byte[] trop = Arrays.copyOf(JPEG, AnalyserImageCommand.TAILLE_MAX + 1);

        for (byte[] mauvaise : new byte[][] {new byte[0], "texte".getBytes(), trop}) {
            envoyer(auteur, rencontre, mauvaise)
                    .andExpect(status().isUnprocessableContent()).andExpect(jsonPath(CODE).value("IMAGE_INVALIDE"));
        }
        mockMvc.perform(post(chemin(rencontre)).contentType(MediaType.IMAGE_PNG).content(JPEG)
                .cookie(cookie(auteur), new Cookie("XSRF-TOKEN", "jeton")).header("X-XSRF-TOKEN", "jeton"))
                .andExpect(status().isUnsupportedMediaType());

        verify(classifieur, never()).noterNudite(any());
    }

    @Test
    void should_refuse_someone_outside_the_encounter_or_too_late() throws Exception {
        UUID ancienne = visiteurs.rencontre(auteur, cible, Instant.now().minus(Duration.ofMinutes(11)));

        envoyer(visiteurs.nouveau(), rencontre, JPEG)
                .andExpect(status().isNotFound()).andExpect(jsonPath(CODE).value("RENCONTRE_INCONNUE"));
        envoyer(auteur, ancienne, JPEG).andExpect(status().isUnprocessableContent());
        mockMvc.perform(post(chemin(rencontre)).contentType(MediaType.IMAGE_JPEG).content(JPEG))
                .andExpect(status().isUnauthorized());

        verify(classifieur, never()).noterNudite(any());
    }

    @Test
    void should_limit_images_of_each_visitor() throws Exception {
        ResultActions dernier = envoyer(auteur, rencontre, JPEG).andExpect(status().isOk());
        // Le compteur se recharge un peu pendant la boucle : le refus peut arriver après le 31e envoi.
        for (int i = 0; i < 60 && dernier.andReturn().getResponse().getStatus() == 200; i++) {
            dernier = envoyer(auteur, rencontre, JPEG);
        }

        dernier.andExpect(status().isTooManyRequests()).andExpect(jsonPath(CODE).value("TROP_D_IMAGES"));
        envoyer(cible, rencontre, JPEG).andExpect(status().isOk());
    }

    @Test
    void should_confirm_report_made_by_hand_with_highest_score_only() throws Exception {
        UUID fiable = visiteurs.fiable();
        UUID vue = visiteurs.rencontre(fiable, cible, Instant.now());
        signalerNudite(fiable, vue);

        for (double note : new double[] {0.1, 0.7, 0.9, 0.65}) {
            noter(note);
            envoyer(fiable, vue, JPEG).andExpect(status().isOk());
        }

        assertThat(signalements()).isEqualTo(1);
        assertThat(jdbc.sql("SELECT note_image FROM signalement WHERE rencontre_id = ?")
                .param(vue).query(Double.class).single()).isEqualTo(0.9);
        assertThat(suspensions.suspenduJusqua(cible)).as("une seule personne").isEmpty();
    }

    @Test
    void should_suspend_when_captures_confirm_reports_of_two_reliable_people() throws Exception {
        noter(0.97);
        UUID premier = visiteurs.fiable();
        UUID second = visiteurs.fiable();
        UUID vueParPremier = visiteurs.rencontre(premier, cible, Instant.now());
        UUID vueParSecond = visiteurs.rencontre(second, cible, Instant.now());
        signalerNudite(premier, vueParPremier);
        signalerNudite(second, vueParSecond);

        envoyer(premier, vueParPremier, JPEG).andExpect(status().isOk());
        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();
        envoyer(second, vueParSecond, JPEG).andExpect(status().isOk());

        assertThat(suspensions.suspenduJusqua(cible)).isPresent();
        assertThat(signalements()).isEqualTo(2);
    }

    @Test
    void should_suspend_once_when_captures_arrive_together() throws Exception {
        noter(0.97);
        List<Callable<Integer>> envois = new ArrayList<>();
        for (int i = 0; i < 2; i++) {
            UUID fiable = visiteurs.fiable();
            UUID vue = visiteurs.rencontre(fiable, cible, Instant.now());
            signalerNudite(fiable, vue);
            for (int capture = 0; capture < 3; capture++) {
                envois.add(() -> envoyer(fiable, vue, JPEG).andReturn().getResponse().getStatus());
            }
        }

        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (Future<Integer> envoi : executor.invokeAll(envois)) {
                assertThat(envoi.get()).isEqualTo(200);
            }
        }

        assertThat(jdbc.sql("SELECT count(*) FROM sanction WHERE visiteur_id = ?")
                .param(cible).query(Integer.class).single()).isEqualTo(1);
    }

    @Test
    void should_not_trust_captures_of_unknown_people_more_than_before() throws Exception {
        noter(0.99);
        for (int i = 0; i < 2; i++) {
            UUID inconnu = visiteurs.nouveau();
            UUID vue = visiteurs.rencontre(inconnu, cible, Instant.now());
            signalerNudite(inconnu, vue);
            envoyer(inconnu, vue, JPEG).andExpect(status().isOk());
        }

        assertThat(suspensions.suspenduJusqua(cible)).isEmpty();
    }

    @Test
    void should_keep_normal_report_when_captures_are_safe_or_analysis_is_down() throws Exception {
        signalerNudite(auteur, rencontre);
        noter(0.59);
        envoyer(auteur, rencontre, JPEG).andExpect(jsonPath(VERDICT).value("DOUTEUSE"));
        when(classifieur.noterNudite(any())).thenThrow(new IndisponibleException("surcharge"));
        envoyer(auteur, rencontre, JPEG).andExpect(status().isServiceUnavailable());

        assertThat(signalements()).isEqualTo(1);
        assertThat(notes()).isZero();
    }

    @Test
    void should_not_add_score_to_report_made_for_another_reason() throws Exception {
        signaler.signaler(SignalerCommand.parPersonne(auteur, rencontre, Motif.SPAM));
        noter(0.97);

        envoyer(auteur, rencontre, JPEG).andExpect(status().isOk());

        assertThat(signalements()).isEqualTo(1);
        assertThat(notes()).isZero();
    }

    private void signalerNudite(UUID visiteur, UUID vue) {
        signaler.signaler(SignalerCommand.parPersonne(visiteur, vue, Motif.NUDITE));
    }

    private int signalements() {
        return jdbc.sql("SELECT count(*) FROM signalement WHERE cible_id = ?")
                .param(cible).query(Integer.class).single();
    }

    private void noter(double note) {
        when(classifieur.noterNudite(any())).thenReturn(note);
    }

    private int notes() {
        return jdbc.sql("SELECT count(*) FROM signalement WHERE cible_id = ? AND note_image IS NOT NULL")
                .param(cible).query(Integer.class).single();
    }

    private ResultActions envoyer(UUID visiteur, UUID vue, byte[] image) throws Exception {
        return mockMvc.perform(post(chemin(vue)).contentType(MediaType.IMAGE_JPEG).content(image)
                .cookie(cookie(visiteur), new Cookie("XSRF-TOKEN", "jeton")).header("X-XSRF-TOKEN", "jeton"));
    }

    private Cookie cookie(UUID visiteur) {
        return new Cookie(CookieVisiteur.NOM, cookies.creer(visiteur).getValue());
    }

    private static String chemin(UUID rencontreId) {
        return "/api/v1/rencontres/" + rencontreId + "/images";
    }
}
