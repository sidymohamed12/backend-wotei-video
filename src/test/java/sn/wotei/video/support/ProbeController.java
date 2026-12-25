package sn.wotei.video.support;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.sql.SQLException;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.springframework.boot.test.context.TestComponent;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import sn.wotei.video.shared.domain.exception.BusinessRuleException;
import sn.wotei.video.shared.domain.exception.ConflictException;
import sn.wotei.video.shared.domain.exception.ForbiddenException;
import sn.wotei.video.shared.domain.exception.NotFoundException;

/** Routes de test : le socle n'a encore aucun endpoint métier. */
@TestComponent
@RestController
public class ProbeController {

    public static final String PATH = "/api/v1/test";
    public static final String SENSITIVE_PATH = "/api/v1/auth/test";
    public static final String TECHNICAL_DETAIL = "detail-technique-interne";

    @GetMapping({PATH, SENSITIVE_PATH})
    public String read() {
        return "ok";
    }

    @PostMapping(PATH)
    public String write(@Valid @RequestBody Payload payload) {
        return payload.nom();
    }

    @GetMapping(PATH + "/erreurs/{type}")
    public String fail(@PathVariable String type) {
        throw switch (type) {
            case "introuvable" -> new NotFoundException("TEST_INTROUVABLE", "message métier") { };
            case "conflit" -> new ConflictException("TEST_CONFLIT", "message métier") { };
            case "regle" -> new BusinessRuleException("TEST_REGLE", "message métier") { };
            case "interdit" -> new ForbiddenException("TEST_INTERDIT", "message métier") { };
            case "acces" -> new AccessDeniedException(TECHNICAL_DETAIL);
            case "version" -> new OptimisticLockingFailureException(TECHNICAL_DETAIL);
            case "doublon" -> new DuplicateKeyException(TECHNICAL_DETAIL);
            case "unique" -> integrityViolation(ConstraintKind.UNIQUE);
            case "non-nul" -> integrityViolation(ConstraintKind.NOT_NULL);
            case "base" -> new DataAccessResourceFailureException(TECHNICAL_DETAIL);
            default -> new IllegalStateException(TECHNICAL_DETAIL);
        };
    }

    private static DataIntegrityViolationException integrityViolation(ConstraintKind kind) {
        return new DataIntegrityViolationException(TECHNICAL_DETAIL, new ConstraintViolationException(
                TECHNICAL_DETAIL, new SQLException(TECHNICAL_DETAIL), "insert", kind, "contrainte"));
    }

    public record Payload(@NotBlank String nom) {
    }
}
