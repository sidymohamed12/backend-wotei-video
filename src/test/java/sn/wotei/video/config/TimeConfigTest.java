package sn.wotei.video.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.DateTimeException;
import java.time.ZoneId;
import org.junit.jupiter.api.Test;

class TimeConfigTest {

    private final TimeConfig config = new TimeConfig();

    @Test
    void should_build_clock_in_configured_zone() {
        ZoneId zone = config.applicationZone("Africa/Dakar");

        assertThat(config.clock(zone).getZone()).isEqualTo(ZoneId.of("Africa/Dakar"));
    }

    @Test
    void should_fail_when_zone_is_unknown() {
        assertThatThrownBy(() -> config.applicationZone("Lune/Mer")).isInstanceOf(DateTimeException.class);
    }
}
