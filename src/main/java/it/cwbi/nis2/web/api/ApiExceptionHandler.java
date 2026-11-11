package it.cwbi.nis2.web.api;

import it.cwbi.nis2.domain.ImmutableDocumentException;
import it.cwbi.nis2.service.BusinessRuleException;
import it.cwbi.nis2.service.DocumentIncompleteException;
import it.cwbi.nis2.service.NotFoundException;
import it.cwbi.nis2.service.Violation;
import java.net.URI;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Errori in formato RFC 9457 (Problem Details) per le API REST. */
@RestControllerAdvice(basePackages = "it.cwbi.nis2.web.api")
public class ApiExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    public ProblemDetail notFound(NotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "non-trovato", e.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    public ProblemDetail businessRule(BusinessRuleException e) {
        return problem(HttpStatus.CONFLICT, "regola-di-processo", e.getMessage());
    }

    @ExceptionHandler(ImmutableDocumentException.class)
    public ProblemDetail immutable(ImmutableDocumentException e) {
        return problem(HttpStatus.CONFLICT, "documento-immutabile", e.getMessage());
    }

    @ExceptionHandler(DocumentIncompleteException.class)
    public ProblemDetail incomplete(DocumentIncompleteException e) {
        ProblemDetail pd = problem(HttpStatus.UNPROCESSABLE_ENTITY, "documento-incompleto", e.getMessage());
        pd.setProperty("documento", e.getDocumentUid());
        pd.setProperty("violazioni", e.getViolations());
        return pd;
    }

    /** Controllo di concorrenza ottimistico (@Version): due utenti hanno modificato lo stesso dato. */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ProblemDetail concurrentModification(OptimisticLockingFailureException e) {
        return problem(HttpStatus.CONFLICT, "modifica-concorrente",
                "Il dato e' stato modificato nel frattempo da un altro utente: rileggerlo e ripetere l'operazione");
    }

    /** Corpo della richiesta non valido (Bean Validation su @RequestBody): stesso formato delle violazioni di documento. */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail invalidBody(MethodArgumentNotValidException e) {
        ProblemDetail pd = problem(HttpStatus.BAD_REQUEST, "richiesta-non-valida", "La richiesta contiene campi non validi");
        pd.setProperty("violazioni", e.getBindingResult().getFieldErrors().stream()
                .map(f -> new Violation(f.getField(), f.getField(), f.getDefaultMessage())).toList());
        return pd;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail unreadableBody(HttpMessageNotReadableException e) {
        return problem(HttpStatus.BAD_REQUEST, "richiesta-non-valida", "Il corpo della richiesta non e' un JSON valido per questa operazione");
    }

    private static ProblemDetail problem(HttpStatus status, String type, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setType(URI.create("urn:cwbi:nis2:errore:" + type));
        return pd;
    }
}
