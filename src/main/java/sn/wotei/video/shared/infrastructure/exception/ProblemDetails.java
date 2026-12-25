package sn.wotei.video.shared.infrastructure.exception;

import org.slf4j.MDC;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import sn.wotei.video.shared.infrastructure.web.filter.RequestIdFilter;

/** Forme unique des erreurs de l'API (RFC 9457), partagée par le handler global et les filtres. */
public final class ProblemDetails {

    public static final String PROPERTY_CODE = "code";
    public static final String PROPERTY_REQUEST_ID = "requestId";

    private ProblemDetails() {
    }

    public static ProblemDetail of(HttpStatusCode status, String code, String detail) {
        return enrich(ProblemDetail.forStatusAndDetail(status, detail), code);
    }

    public static ProblemDetail enrich(ProblemDetail problem, String code) {
        problem.setProperty(PROPERTY_CODE, code);
        problem.setProperty(PROPERTY_REQUEST_ID, MDC.get(RequestIdFilter.MDC_REQUEST_ID));
        return problem;
    }
}
