package sn.jokko.moderation.infrastructure.config;

import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import sn.jokko.moderation.domain.port.out.ClassifieurImagePort;
import sn.jokko.moderation.infrastructure.images.AnalyseMediaAdapter;
import sn.jokko.moderation.infrastructure.images.ClassifieurAvecSecours;

@Configuration
public class ImagesConfig {

    /** Court : quand la liaison entre les serveurs est coupée, rien ne répond et chaque image attendrait pour rien. */
    private static final Duration DELAI_CONNEXION = Duration.ofMillis(500);

    @Bean
    public ClassifieurImagePort classifieurImage(ImagesProperties properties, Clock clock) {
        ClassifieurImagePort principal = analyse(properties, properties.url());
        return properties.avecSecours()
                ? new ClassifieurAvecSecours(principal, analyse(properties, properties.urlSecours()), clock)
                : principal;
    }

    private static ClassifieurImagePort analyse(ImagesProperties properties, String url) {
        // HTTP/1.1 : le serveur Python ne connaît pas le passage à HTTP/2 que le client Java propose.
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(DELAI_CONNEXION)
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.delaiAppel());
        return new AnalyseMediaAdapter(RestClient.builder().requestFactory(requestFactory), url, properties.jeton());
    }
}
