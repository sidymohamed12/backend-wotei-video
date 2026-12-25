package sn.wotei.video.config;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.regex.MatchResult;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class EnvExampleConsistencyTest {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\$\\{([A-Z][A-Z0-9_]*)");
    private static final Path ENV_EXAMPLE = Path.of(".env.example");
    private static final Path PROD_COMPOSE = Path.of("docker-compose.prod.yml");

    @ParameterizedTest
    @ValueSource(strings = {
        "src/main/resources/application.yml",
        "src/main/resources/application-prod.yml",
        "docker-compose.prod.yml"
    })
    void should_document_every_variable_in_env_example(String file) throws IOException {
        Set<String> used = PLACEHOLDER.matcher(Files.readString(Path.of(file))).results()
                .map(MatchResult::group)
                .map(placeholder -> placeholder.substring(2))
                .collect(Collectors.toSet());

        Set<String> documented = Files.readAllLines(ENV_EXAMPLE).stream()
                .filter(line -> !line.startsWith("#") && line.contains("="))
                .map(line -> line.substring(0, line.indexOf('=')))
                .collect(Collectors.toSet());

        assertThat(used).isNotEmpty();
        assertThat(documented).containsAll(used);
    }

    @Test
    void should_activate_prod_profile_when_using_prod_compose() throws IOException {
        assertThat(Files.readString(PROD_COMPOSE)).contains("SPRING_PROFILES_ACTIVE: prod");
    }
}
