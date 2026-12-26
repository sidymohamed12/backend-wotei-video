package sn.jokko.shared.infrastructure.localisation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import sn.jokko.shared.domain.port.out.LocalisationPort;

/** Base d'essai : src/test/resources/pays-ip, avec des adresses réservées à la documentation. */
class LocalisationTest {

    private final LocalisationPort localisation = new LocalisationConfig()
            .localisation(new LocalisationProperties(true, "src/test/resources/pays-ip", LocalisationPort.INCONNU));

    @TempDir
    private Path dossier;

    @ParameterizedTest
    @CsvSource({
        "198.51.100.0, KE", "198.51.100.127, KE", "203.0.113.42, FR", "203.0.113.255, FR",
        "2001:db8::1, CI", "2001:db8:ffff:ffff:ffff:ffff:ffff:ffff, CI", "::ffff:203.0.113.7, FR",
        "[2001:db8::1], CI"
    })
    void should_find_country(String adresse, String pays) {
        assertThat(localisation.paysDe(adresse)).isEqualTo(pays);
    }

    /** Avant, entre et après les plages, puis un code qui n'est pas un pays. */
    @ParameterizedTest
    @ValueSource(strings = {"1.1.1.1", "198.51.100.128", "223.1.1.1", "127.0.0.1", "::1", "2001:db9::", "192.0.2.1"})
    void should_be_unknown_when_no_country_matches(String adresse) {
        assertThat(localisation.paysDe(adresse)).isEqualTo(LocalisationPort.INCONNU);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"jokko.example", "999.1.1.1", "::::", "[2001:db8::1", "[jokko.example]", "203.0.113.42, 1.1.1.1"})
    void should_be_unknown_when_address_is_not_an_ip(String adresse) {
        assertThat(localisation.paysDe(adresse)).isEqualTo(LocalisationPort.INCONNU);
    }

    @Test
    void should_use_default_country_without_database() {
        LocalisationPort sansBase =
                new LocalisationConfig().localisation(new LocalisationProperties(false, "", "SN"));

        assertThat(sansBase.paysDe("203.0.113.42")).isEqualTo("SN");
    }

    @Test
    void should_not_start_with_an_unusable_database() throws IOException {
        Path vide = Files.writeString(dossier.resolve("vide.csv"), "\n");
        Path desordre = Files.writeString(dossier.resolve("desordre.csv"), "2.0.0.0,2.0.0.9,FR\n1.0.0.0,1.0.0.9,SN\n");
        List<Path> fichiersVides = List.of(vide);
        List<Path> fichiersEnDesordre = List.of(desordre);

        assertThatThrownBy(() -> PlagesIp.lire(fichiersVides)).hasMessageContaining("vide");
        assertThatThrownBy(() -> PlagesIp.lire(fichiersEnDesordre)).hasMessageContaining("non triée");
    }
}
