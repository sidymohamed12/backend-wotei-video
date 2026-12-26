package sn.jokko.shared.infrastructure.telegram;

import java.net.http.HttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import sn.jokko.shared.domain.port.out.MessageAdminPort;

@Configuration
public class TelegramConfig {

    /** Sans robot, donc en développement seulement, le message s'affiche dans la console. */
    @Bean
    public MessageAdminPort messageAdmin(TelegramProperties properties) {
        if (!properties.configure()) {
            return new MessageAdminConsole();
        }
        HttpClient httpClient = HttpClient.newBuilder().connectTimeout(properties.delaiAppel()).build();
        JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);
        requestFactory.setReadTimeout(properties.delaiAppel());
        return new TelegramAdapter(RestClient.builder().requestFactory(requestFactory), properties);
    }
}
