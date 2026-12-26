package sn.jokko.shared.infrastructure.exception;

import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import sn.jokko.shared.domain.exception.BusinessRuleException;
import sn.jokko.shared.domain.exception.ConflictException;
import sn.jokko.shared.domain.exception.DomainException;
import sn.jokko.shared.domain.exception.ForbiddenException;
import sn.jokko.shared.domain.exception.IndisponibleException;
import sn.jokko.shared.domain.exception.NotFoundException;
import sn.jokko.shared.domain.exception.TooManyRequestsException;

/** Seul endroit où une exception devient une réponse HTTP. */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String PROPERTY_ERRORS = "erreurs";
    private static final String CODE_INVALID_REQUEST = "REQUETE_INVALIDE";

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail handleNotFound(NotFoundException exception) {
        return problem(HttpStatus.NOT_FOUND, exception);
    }

    @ExceptionHandler(ConflictException.class)
    public ProblemDetail handleConflict(ConflictException exception) {
        return problem(HttpStatus.CONFLICT, exception);
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ProblemDetail handleBusinessRule(BusinessRuleException exception) {
        return problem(HttpStatus.UNPROCESSABLE_CONTENT, exception);
    }

    @ExceptionHandler(ForbiddenException.class)
    public ProblemDetail handleForbidden(ForbiddenException exception) {
        return problem(HttpStatus.FORBIDDEN, exception);
    }

    @ExceptionHandler(IndisponibleException.class)
    public ProblemDetail handleIndisponible(IndisponibleException exception) {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, exception);
    }

    @ExceptionHandler(TooManyRequestsException.class)
    public ProblemDetail handleTooManyRequests(TooManyRequestsException exception) {
        return problem(HttpStatus.TOO_MANY_REQUESTS, exception);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException exception) {
        return ProblemDetails.of(HttpStatus.FORBIDDEN, "ACCES_REFUSE", "Accès refusé.");
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail handleOptimisticLocking(OptimisticLockingFailureException exception) {
        return ProblemDetails.of(HttpStatus.CONFLICT, "MODIFICATION_CONCURRENTE",
                "La ressource a été modifiée entre-temps.");
    }

    /** Seule une contrainte d'unicité est un conflit. Les autres violations sont des défauts du code. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDataIntegrity(DataIntegrityViolationException exception) {
        if (isUniqueViolation(exception)) {
            return ProblemDetails.of(HttpStatus.CONFLICT, "DOUBLON", "La ressource existe déjà.");
        }
        return handleUnexpected(exception);
    }

    @ExceptionHandler({CannotCreateTransactionException.class, DataAccessResourceFailureException.class})
    public ProblemDetail handleUnavailable(Exception exception) {
        log.error("Ressource de données indisponible", exception);
        return ProblemDetails.of(HttpStatus.SERVICE_UNAVAILABLE, "SERVICE_INDISPONIBLE",
                "Le service est momentanément indisponible.");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception exception) {
        log.error("Erreur inattendue", exception);
        return ProblemDetails.of(HttpStatus.INTERNAL_SERVER_ERROR, "ERREUR_INTERNE",
                "Une erreur inattendue est survenue.");
    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        List<FieldProblem> errors = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> new FieldProblem(error.getField(), error.getDefaultMessage()))
                .toList();
        ProblemDetail problem = ProblemDetails.of(status, CODE_INVALID_REQUEST, "La requête contient des erreurs.");
        problem.setProperty(PROPERTY_ERRORS, errors);
        return handleExceptionInternal(exception, problem, headers, status, request);
    }

    /** Complète les erreurs standard de Spring MVC avec le code et l'identifiant de requête. */
    @Override
    protected ResponseEntity<Object> createResponseEntity(
            Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (body instanceof ProblemDetail problem && !hasCode(problem)) {
            ProblemDetails.enrich(problem, status.value() == HttpStatus.NOT_FOUND.value()
                    ? "RESSOURCE_INTROUVABLE"
                    : CODE_INVALID_REQUEST);
        }
        return super.createResponseEntity(body, headers, status, request);
    }

    private static boolean hasCode(ProblemDetail problem) {
        return problem.getProperties() != null && problem.getProperties().containsKey(ProblemDetails.PROPERTY_CODE);
    }

    private static boolean isUniqueViolation(DataIntegrityViolationException exception) {
        if (exception instanceof DuplicateKeyException) {
            return true;
        }
        return exception.getCause() instanceof ConstraintViolationException violation
                && violation.getKind() == ConstraintKind.UNIQUE;
    }

    private static ProblemDetail problem(HttpStatus status, DomainException exception) {
        return ProblemDetails.of(status, exception.code(), exception.getMessage());
    }

    private record FieldProblem(String champ, String message) {
    }
}
