package it.cwbi.nis2.web.api;

import it.cwbi.nis2.domain.ImmutableDocumentException;
import it.cwbi.nis2.service.BusinessRuleException;
import it.cwbi.nis2.service.DocumentIncompleteException;
import it.cwbi.nis2.service.NotFoundException;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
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

    private static ProblemDetail problem(HttpStatus status, String type, String detail) {
        ProblemDetail pd = ProblemDetail.forStatusAndDetail(status, detail);
        pd.setType(URI.create("urn:cwbi:nis2:errore:" + type));
        return pd;
    }
}
