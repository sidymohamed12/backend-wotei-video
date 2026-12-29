package sn.jokko.acces.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import java.time.Clock;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import sn.jokko.acces.domain.port.out.InvitationRepository;
import sn.jokko.acces.infrastructure.config.AccesProperties;
import sn.jokko.acces.infrastructure.config.ConfigurationReglesAcces;

class AccesPropertiesTest {

    private static final String SECRET = "0123456789012345678901234567890123456789";
    private static final String CODE = "DAKAR-2026";

    @Test
    void should_accept_only_listed_invitations() {
        ConfigurationReglesAcces regles = regles(proprietes(List.of(CODE), SECRET));

        assertThat(regles.accepteInvitation(" " + CODE + " ")).isTrue();
        assertThat(regles.accepteInvitation("AUTRE")).isFalse();
        assertThat(regles.accepteInvitation(null)).isFalse();
    }

    @Test
    void should_accept_everyone_when_no_invitation_is_configured() {
        assertThat(regles(proprietes(List.of(), SECRET)).accepteInvitation(null)).isTrue();
    }

    @Test
    void should_refuse_weak_or_missing_secret() {
        assertThat(proprietes(List.of(), "court").isSecretSuffisant()).isFalse();
        assertThat(proprietes(List.of(), "change-me-change-me-change-me-change-me").isSecretSuffisant()).isFalse();
        assertThat(proprietes(List.of(), null).isSecretSuffisant()).isFalse();
        assertThat(proprietes(List.of(), SECRET).isSecretSuffisant()).isTrue();
    }

    @Test
    void should_never_print_secret_nor_codes() {
        assertThat(proprietes(List.of(CODE), SECRET)).asString().doesNotContain(SECRET, CODE);
    }

    private static ConfigurationReglesAcces regles(AccesProperties proprietes) {
        return new ConfigurationReglesAcces(proprietes, mock(InvitationRepository.class), Clock.systemUTC());
    }

    private static AccesProperties proprietes(List<String> codes, String secret) {
        return new AccesProperties("2026-12-29", codes, secret, true, Duration.ofDays(365), 3);
    }
}
