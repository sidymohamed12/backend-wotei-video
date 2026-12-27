package sn.jokko.rencontre.infrastructure.redis;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import sn.jokko.rencontre.domain.model.Participation;
import sn.jokko.rencontre.domain.model.RaisonFin;
import sn.jokko.rencontre.domain.model.Recherche;
import sn.jokko.rencontre.domain.model.TypeAppel;
import sn.jokko.rencontre.domain.port.in.RejoindreFileUseCase;
import sn.jokko.rencontre.domain.port.out.FileAttentePort;
import sn.jokko.rencontre.domain.port.out.RencontreRepository;
import sn.jokko.rencontre.infrastructure.config.RencontreProperties;
import sn.jokko.support.IntegrationTest;

@IntegrationTest
class AppariementConcurrentTest {

    private static final String PAYS = "SN";
    private static final Recherche VIDEO = new Recherche(PAYS, TypeAppel.VIDEO);
    private static final Recherche VOCAL = new Recherche(PAYS, TypeAppel.VOCAL);
    private static final int VISITEURS = 200;

    @Autowired
    private FileAttentePort file;

    @Autowired
    private RencontreRepository rencontres;

    @Autowired
    private RejoindreFileUseCase rejoindre;

    @Autowired
    private StringRedisTemplate redis;

    @Autowired
    private JdbcClient jdbc;

    @BeforeEach
    void viderRedis() {
        redis.delete(redis.keys("jokko:*"));
    }

    @Test
    void should_never_match_a_visitor_twice_when_200_join_together() throws Exception {
        List<UUID> visiteurs = Stream.generate(UUID::randomUUID).limit(VISITEURS).toList();

        List<Participation> trouvees = lancerEnsemble(visiteurs);

        Set<UUID> apparies = new HashSet<>();
        for (Participation participation : trouvees) {
            assertThat(apparies.add(participation.visiteurId())).isTrue();
            assertThat(apparies.add(participation.pairId())).isTrue();
        }
        assertThat(apparies).containsExactlyInAnyOrderElementsOf(visiteurs);
    }

    @Test
    void should_store_and_close_encounter_once() {
        Participation participation = apparierDeux(UUID.randomUUID(), UUID.randomUUID());
        rencontres.enregistrer(participation, Instant.now());

        boolean premier = rencontres.terminer(
                participation.rencontreId(), RaisonFin.SUIVANT, Instant.now());
        boolean second = rencontres.terminer(
                participation.rencontreId(), RaisonFin.ARRET, Instant.now());

        assertThat(premier).isTrue();
        assertThat(second).isFalse();
        assertThat(jdbc.sql("SELECT raison_fin FROM rencontre WHERE id = ?")
                .param(participation.rencontreId()).query(String.class).single()).isEqualTo("SUIVANT");
        assertThat(jdbc.sql("SELECT count(*) FROM participant_rencontre WHERE rencontre_id = ? AND quitte_le IS NULL")
                .param(participation.rencontreId()).query(Integer.class).single()).isZero();
    }

    @Test
    void should_match_again_after_a_crash_left_an_encounter_open() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        Participation oubliee = apparierDeux(a, b);
        rencontres.enregistrer(oubliee, Instant.now());
        file.liberer(oubliee, false);

        Participation nouvelle = apparierDeux(a, b);
        rencontres.enregistrer(nouvelle, Instant.now());

        assertThat(jdbc.sql("SELECT raison_fin FROM rencontre WHERE id = ?")
                .param(oubliee.rencontreId()).query(String.class).single()).isEqualTo("ERREUR_SERVEUR");
        assertThat(rencontres.terminer(nouvelle.rencontreId(), RaisonFin.ARRET, Instant.now())).isTrue();
    }

    @Test
    void should_reunite_at_once_visitors_who_left_each_other_when_nobody_else_waits() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        for (int fois = 0; fois < 3; fois++) {
            file.liberer(apparierDeux(a, b), true);
        }

        assertThat(apparierDeux(a, b).pairId()).isEqualTo(a);
    }

    @Test
    void should_prefer_someone_else_to_the_visitor_just_left() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        file.liberer(apparierDeux(a, b), true);
        mettreEnAttente(b, 1);
        mettreEnAttente(c, 2);

        assertThat(file.apparier(a, VIDEO, UUID.randomUUID()).orElseThrow().pairId()).isEqualTo(c);
    }

    @Test
    void should_choose_the_visitor_left_the_longest_ago_when_all_are_recent() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        long maintenant = Instant.now().toEpochMilli();
        redis.opsForZSet().add("jokko:recents:" + a, b.toString(), maintenant - 1_000);
        redis.opsForZSet().add("jokko:recents:" + a, c.toString(), maintenant - 60_000);
        mettreEnAttente(b, 1);
        mettreEnAttente(c, 2);

        assertThat(file.apparier(a, VIDEO, UUID.randomUUID()).orElseThrow().pairId()).isEqualTo(c);
        assertThat(file.participationEnCours(b)).isEmpty();
    }

    @Test
    void should_keep_visitors_apart_until_the_configured_delay_even_when_alone() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        UUID c = UUID.randomUUID();
        FileAttentePort avant = fileAvecAttente(15, Duration.ZERO);
        avant.liberer(apparierDeux(a, b), true);

        assertThat(avant.apparier(a, VIDEO, UUID.randomUUID())).isEmpty();
        assertThat(avant.apparier(b, VIDEO, UUID.randomUUID())).isEmpty();
        assertThat(fileAvecAttente(15, Duration.ofMinutes(14)).apparier(b, VIDEO, UUID.randomUUID())).isEmpty();
        assertThat(redis.getExpire("jokko:recents:" + a, TimeUnit.MINUTES)).isGreaterThanOrEqualTo(14);
        assertThat(fileAvecAttente(15, Duration.ofMinutes(16)).apparier(b, VIDEO, UUID.randomUUID())
                .orElseThrow().pairId()).isEqualTo(a);

        avant.liberer(avant.participationEnCours(a).orElseThrow(), true);
        assertThat(avant.apparier(a, VIDEO, UUID.randomUUID())).isEmpty();
        assertThat(avant.apparier(c, VIDEO, UUID.randomUUID()).orElseThrow().pairId()).isEqualTo(a);
    }

    @Test
    void should_reunite_visitors_after_technical_failure() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        file.liberer(apparierDeux(a, b), false);

        assertThat(apparierDeux(a, b).pairId()).isEqualTo(a);
    }

    @Test
    void should_ignore_visitor_who_left_the_queue() {
        UUID parti = UUID.randomUUID();
        file.apparier(parti, VIDEO, UUID.randomUUID());
        file.quitter(parti);

        assertThat(file.apparier(UUID.randomUUID(), VIDEO, UUID.randomUUID())).isEmpty();
        assertThat(file.prolonger(parti)).isEmpty();
    }

    @Test
    void should_free_both_when_they_are_not_connected() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        rejoindre.rejoindre(a, VIDEO);
        rejoindre.rejoindre(b, VIDEO);

        assertThat(file.participationEnCours(a)).isEmpty();
        assertThat(file.participationEnCours(b)).isEmpty();
    }

    @Test
    void should_match_visitors_from_different_countries() {
        UUID a = UUID.randomUUID();
        UUID b = UUID.randomUUID();
        file.apparier(a, new Recherche("SN", TypeAppel.VIDEO), UUID.randomUUID());

        Participation deB = file.apparier(b, new Recherche("FR", TypeAppel.VIDEO), UUID.randomUUID()).orElseThrow();
        Participation deA = file.participationEnCours(a).orElseThrow();

        assertThat(deB).extracting(Participation::pays, Participation::paysPair).containsExactly("FR", "SN");
        assertThat(deA).extracting(Participation::pays, Participation::paysPair).containsExactly("SN", "FR");
        assertThat(file.participationEnCours(b)).contains(deB);
    }

    @Test
    void should_leave_the_shared_queue() {
        UUID a = UUID.randomUUID();
        file.apparier(a, new Recherche("SN", TypeAppel.VIDEO), UUID.randomUUID());

        file.quitter(a);

        assertThat(file.apparier(UUID.randomUUID(), new Recherche("FR", TypeAppel.VIDEO), UUID.randomUUID())).isEmpty();
    }

    @Test
    void should_match_voice_only_with_voice() {
        UUID enVideo = UUID.randomUUID();
        UUID enVocal = UUID.randomUUID();
        assertThat(file.apparier(enVideo, VIDEO, UUID.randomUUID())).isEmpty();
        assertThat(file.apparier(enVocal, VOCAL, UUID.randomUUID())).isEmpty();

        assertThat(file.prolonger(enVocal)).contains(VOCAL);
        assertThat(file.apparier(UUID.randomUUID(), VOCAL, UUID.randomUUID()).orElseThrow().pairId())
                .isEqualTo(enVocal);
        assertThat(file.apparier(UUID.randomUUID(), VIDEO, UUID.randomUUID()).orElseThrow().pairId())
                .isEqualTo(enVideo);
    }

    @Test
    void should_forget_the_first_choice_when_visitor_changes_call_type() {
        UUID indecis = UUID.randomUUID();
        file.apparier(indecis, VIDEO, UUID.randomUUID());
        file.apparier(indecis, VOCAL, UUID.randomUUID());

        assertThat(file.apparier(UUID.randomUUID(), VIDEO, UUID.randomUUID())).isEmpty();
        assertThat(file.apparier(UUID.randomUUID(), VOCAL, UUID.randomUUID()).orElseThrow().pairId())
                .isEqualTo(indecis);
    }

    @Test
    void should_leave_the_voice_queue() {
        UUID parti = UUID.randomUUID();
        file.apparier(parti, VOCAL, UUID.randomUUID());

        file.quitter(parti);

        assertThat(file.prolonger(parti)).isEmpty();
        assertThat(redis.opsForZSet().score("jokko:file:vocal", parti.toString())).isNull();
    }

    private FileAttentePort fileAvecAttente(int minutes, Duration plusTard) {
        Duration dixMinutes = Duration.ofMinutes(10);
        return new RedisFileAttenteAdapter(redis,
                new RencontreProperties(dixMinutes, dixMinutes, dixMinutes, dixMinutes, dixMinutes, minutes),
                Clock.offset(Clock.systemUTC(), plusTard));
    }

    /** Directement dans Redis : par la file, deux visiteurs en attente seraient mis ensemble. */
    private void mettreEnAttente(UUID visiteur, int rang) {
        redis.opsForValue().set("jokko:etat:" + visiteur, "EN_ATTENTE|VIDEO|" + PAYS);
        redis.opsForZSet().add("jokko:file", visiteur.toString(), rang);
    }

    private Participation apparierDeux(UUID a, UUID b) {
        assertThat(file.apparier(a, VIDEO, UUID.randomUUID())).isEmpty();
        return file.apparier(b, VIDEO, UUID.randomUUID()).orElseThrow();
    }

    private List<Participation> lancerEnsemble(List<UUID> visiteurs) throws Exception {
        CountDownLatch depart = new CountDownLatch(1);
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<Optional<Participation>>> resultats = visiteurs.stream()
                    .map(visiteur -> executor.submit(() -> {
                        depart.await();
                        return file.apparier(visiteur, VIDEO, UUID.randomUUID());
                    }))
                    .toList();
            depart.countDown();
            List<Participation> trouvees = new ArrayList<>();
            for (Future<Optional<Participation>> resultat : resultats) {
                resultat.get().ifPresent(trouvees::add);
            }
            return trouvees;
        }
    }
}
