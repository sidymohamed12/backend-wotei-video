package sn.wotei.video.acces.infrastructure.turnstile;

import java.net.http.HttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import sn.wotei.video.acces.domain.port.out.AntiRobotPort;

@Configuration
public class TurnstileConfig {

    /** Sans clé, donc en développement, tout le monde passe. */
    @Bean
    public AntiRobotPort antiRobot(TurnstileProperties properties) {
        if (!properties.configure()) {
            return jeton -> true;
        }
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.delaiAppel()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.delaiAppel());
        return new TurnstileAdapter(RestClient.builder().requestFactory(requestFactory), properties);
    }
}
