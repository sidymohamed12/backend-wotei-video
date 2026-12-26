package sn.jokko.moderation.infrastructure.config;

import java.net.http.HttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import sn.jokko.moderation.domain.port.out.ClassifieurImagePort;
import sn.jokko.moderation.infrastructure.images.AnalyseMediaAdapter;

@Configuration
public class ImagesConfig {

    @Bean
    public ClassifieurImagePort classifieurImage(ImagesProperties properties) {
        // HTTP/1.1 : le serveur Python ne connaît pas le passage à HTTP/2 que le client Java propose.
        HttpClient httpClient = HttpClient.newBuilder()
                .version(HttpClient.Version.HTTP_1_1)
                .connectTimeout(properties.delaiAppel())
                .build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.delaiAppel());
        return new AnalyseMediaAdapter(RestClient.builder().requestFactory(requestFactory), properties);
    }
}
