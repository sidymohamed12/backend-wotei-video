package sn.jokko.moderation.domain.exception;

import sn.jokko.shared.domain.exception.BusinessRuleException;

public class ImageInvalideException extends BusinessRuleException {

    public ImageInvalideException() {
        super("IMAGE_INVALIDE", "L'image doit être un JPEG de 100 Ko au plus et de 1920 pixels de côté au plus.");
    }
}
