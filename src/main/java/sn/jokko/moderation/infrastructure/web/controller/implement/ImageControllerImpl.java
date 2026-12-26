package sn.jokko.moderation.infrastructure.web.controller.implement;

import java.io.IOException;
import java.io.InputStream;
import java.security.Principal;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;
import sn.jokko.moderation.domain.command.AnalyserImageCommand;
import sn.jokko.moderation.domain.port.in.AnalyserImageUseCase;
import sn.jokko.moderation.infrastructure.web.controller.ImageController;
import sn.jokko.moderation.infrastructure.web.dto.response.VerdictResponse;

@RestController
@RequiredArgsConstructor
public class ImageControllerImpl implements ImageController {

    private final AnalyserImageUseCase images;

    /** Lu en mémoire et borné : un envoi « multipart » passerait par un fichier temporaire. */
    @Override
    public VerdictResponse analyser(Principal visiteur, UUID rencontreId, InputStream image) throws IOException {
        byte[] jpeg = image.readNBytes(AnalyserImageCommand.TAILLE_MAX + 1);
        return new VerdictResponse(images.analyser(
                new AnalyserImageCommand(UUID.fromString(visiteur.getName()), rencontreId, jpeg)));
    }
}
