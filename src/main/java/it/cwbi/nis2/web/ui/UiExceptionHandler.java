package it.cwbi.nis2.web.ui;

import it.cwbi.nis2.service.NotFoundException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

/** Errori dell'interfaccia: pagina dedicata con il codice di stato corretto, senza dettagli tecnici. */
@ControllerAdvice(basePackages = "it.cwbi.nis2.web.ui")
public class UiExceptionHandler {

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(Model model) {
        model.addAttribute("status", 404);
        return "error";
    }

    /** Controllo di concorrenza ottimistico: un altro utente ha salvato lo stesso incidente o documento. */
    @ExceptionHandler(OptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String concurrentModification(Model model) {
        model.addAttribute("status", 409);
        return "error";
    }
}
