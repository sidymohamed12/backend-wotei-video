package sn.jokko.moderation.infrastructure.images;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import sn.jokko.moderation.domain.exception.ImageInvalideException;
import sn.jokko.moderation.domain.port.out.ClassifieurImagePort;
import sn.jokko.shared.domain.exception.IndisponibleException;

/** Appelle le service Python interne (ADR 0012). S'il ne répond pas, aucune sanction n'est prise. */
@Slf4j
public class AnalyseMediaAdapter implements ClassifieurImagePort {

    private static final String ENTETE_JETON = "X-Service-Token";

    private final RestClient client;

    public AnalyseMediaAdapter(RestClient.Builder builder, String url, String jeton) {
        this.client = builder.baseUrl(url).defaultHeader(ENTETE_JETON, jeton).build();
    }

    @Override
    public double noterNudite(byte[] jpeg) {
        try {
            Reponse reponse = client.post().uri("/v1/images/analyses")
                    .contentType(MediaType.IMAGE_JPEG)
                    .body(jpeg)
                    .retrieve()
                    .body(Reponse.class);
            if (reponse == null || reponse.scores() == null || reponse.scores().nudite() == null) {
                throw indisponible("réponse illisible");
            }
            return reponse.scores().nudite();
        } catch (HttpClientErrorException exception) {
            if (exception.getStatusCode().isSameCodeAs(HttpStatus.UNPROCESSABLE_CONTENT)) {
                throw new ImageInvalideException();
            }
            throw indisponible("refus " + exception.getStatusCode().value());
        } catch (HttpServerErrorException.ServiceUnavailable exception) {
            log.warn("Analyse d'image surchargée");
            throw new AnalyseSurchargeeException();
        } catch (RestClientException exception) {
            throw indisponible(exception.getClass().getSimpleName());
        }
    }

    /** Une ligne sans pile d'appels : pendant une panne, il en arrive une par image. */
    private static IndisponibleException indisponible(String cause) {
        log.warn("Analyse d'image indisponible : {}", cause);
        return new IndisponibleException("L'analyse des images est momentanément indisponible.");
    }

    record Reponse(Scores scores) {
    }

    record Scores(Double nudite) {
    }
}
