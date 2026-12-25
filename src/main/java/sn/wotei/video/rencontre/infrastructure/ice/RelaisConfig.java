package sn.wotei.video.rencontre.infrastructure.ice;

import java.net.http.HttpClient;
import java.util.List;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import sn.wotei.video.rencontre.domain.model.AccesIce;
import sn.wotei.video.rencontre.domain.model.ServeurIce;
import sn.wotei.video.rencontre.domain.port.out.ServeursIcePort;

@Configuration
public class RelaisConfig {

    /** Sans clé Cloudflare, donc en développement, la vidéo passe en direct entre les deux navigateurs. */
    @Bean
    public ServeursIcePort serveursIce(RelaisProperties properties) {
        if (!properties.configure()) {
            AccesIce direct = new AccesIce(List.of(new ServeurIce(properties.stunSecours(), null, null)), false);
            return () -> direct;
        }
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.delaiAppel()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.delaiAppel());
        return new CloudflareIceAdapter(RestClient.builder().requestFactory(requestFactory), properties);
    }
}
