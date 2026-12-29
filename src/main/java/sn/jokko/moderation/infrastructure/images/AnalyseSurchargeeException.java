package sn.jokko.moderation.infrastructure.images;

import sn.jokko.shared.domain.exception.IndisponibleException;

/** L'analyse marche mais refuse une image de trop : ce n'est pas une panne. */
class AnalyseSurchargeeException extends IndisponibleException {

    AnalyseSurchargeeException() {
        super("Trop d'images à analyser en ce moment.");
    }
}
