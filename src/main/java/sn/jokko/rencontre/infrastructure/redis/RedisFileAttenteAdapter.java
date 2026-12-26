package sn.jokko.rencontre.infrastructure.redis;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;
import sn.jokko.rencontre.domain.model.Participation;
import sn.jokko.rencontre.domain.model.Role;
import sn.jokko.rencontre.domain.port.out.BlocageRepository;
import sn.jokko.rencontre.domain.port.out.FileAttentePort;
import sn.jokko.rencontre.infrastructure.config.RencontreProperties;

/**
 * File d'attente dans Redis (ADR 0005). L'état vaut EN_ATTENTE|pays, ou
 * APPARIE|pays|rencontre|pair|rôle|pays du pair. Tous les pays partagent la même file (ADR 0015).
 */
@Component
public class RedisFileAttenteAdapter implements FileAttentePort {

    private static final String FILE = "jokko:file";
    private static final String ETAT = "jokko:etat:";
    private static final String RECENTS = "jokko:recents:";
    private static final String EN_ATTENTE = "EN_ATTENTE";
    private static final String SEPARATEUR = "\\|";
    private static final int TAILLE_APPARIE = 6;
    private static final String CANDIDATS_MAX = "50";

    private static final RedisScript<String> APPARIER = script("redis/apparier.lua");
    private static final RedisScript<String> QUITTER = script("redis/quitter.lua");
    private static final RedisScript<String> LIBERER = script("redis/liberer.lua");

    private final StringRedisTemplate redis;
    private final RencontreProperties properties;
    private final BlocageRepository blocages;
    private final Clock clock;

    public RedisFileAttenteAdapter(
            StringRedisTemplate redis, RencontreProperties properties, BlocageRepository blocages, Clock clock) {
        this.redis = redis;
        this.properties = properties;
        this.blocages = blocages;
        this.clock = clock;
    }

    @Override
    public Optional<Participation> apparier(UUID visiteurId, String pays, UUID rencontreId) {
        String trouve = redis.execute(APPARIER,
                List.of(FILE, ETAT + visiteurId, RECENTS + visiteurId),
                visiteurId.toString(),
                maintenant(),
                rencontreId.toString(),
                pays,
                ETAT,
                String.valueOf(properties.dureeEtat().toSeconds()),
                CANDIDATS_MAX,
                String.valueOf(properties.delaiRetrouver().toMillis()),
                String.valueOf(properties.delaiRetrouverPeuDeMonde().toMillis()),
                String.valueOf(properties.seuilPeuDeMonde()),
                bloques(visiteurId));
        if (trouve == null || trouve.isEmpty()) {
            return Optional.empty();
        }
        String[] candidat = trouve.split(SEPARATEUR);
        return Optional.of(new Participation(
                rencontreId, visiteurId, UUID.fromString(candidat[0]), Role.INITIATEUR, pays, candidat[1]));
    }

    @Override
    public void quitter(UUID visiteurId) {
        redis.execute(QUITTER, List.of(ETAT + visiteurId, FILE), visiteurId.toString());
    }

    @Override
    public Optional<Participation> participationEnCours(UUID visiteurId) {
        return etat(visiteurId)
                .filter(parties -> parties.length == TAILLE_APPARIE)
                .map(parties -> new Participation(UUID.fromString(parties[2]), visiteurId,
                        UUID.fromString(parties[3]), Role.valueOf(parties[4]), parties[1], parties[5]));
    }

    @Override
    public Optional<String> prolonger(UUID visiteurId) {
        redis.expire(ETAT + visiteurId, properties.dureeEtat());
        return etat(visiteurId)
                .filter(parties -> EN_ATTENTE.equals(parties[0]))
                .map(parties -> parties[1]);
    }

    @Override
    public void liberer(Participation participation, boolean eviterDeSeRetrouver) {
        UUID a = participation.visiteurId();
        UUID b = participation.pairId();
        redis.execute(LIBERER,
                List.of(ETAT + a, ETAT + b, RECENTS + a, RECENTS + b),
                participation.rencontreId().toString(),
                a.toString(),
                b.toString(),
                eviterDeSeRetrouver ? "1" : "0",
                maintenant(),
                String.valueOf(properties.delaiRetrouver().toMillis()));
    }

    private Optional<String[]> etat(UUID visiteurId) {
        return Optional.ofNullable(redis.opsForValue().get(ETAT + visiteurId))
                .map(valeur -> valeur.split(SEPARATEUR));
    }

    private String bloques(UUID visiteurId) {
        return blocages.bloquesAvec(visiteurId).stream().map(UUID::toString).collect(Collectors.joining(","));
    }

    private String maintenant() {
        return String.valueOf(clock.millis());
    }

    private static RedisScript<String> script(String chemin) {
        return RedisScript.of(new ClassPathResource(chemin), String.class);
    }
}
