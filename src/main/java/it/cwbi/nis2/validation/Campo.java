package it.cwbi.nis2.validation;

import it.cwbi.nis2.domain.DocumentType;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Metadati di presentazione di un campo del modulo di notifica.
 * {@link #previstoIn()} elenca gli adempimenti in cui il campo compare (anche se facoltativo);
 * l'obbligatorieta' e' invece dedotta dai vincoli Bean Validation e dai rispettivi gruppi.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Campo {
    String etichetta();
    String sezione();
    int ordine();
    DocumentType[] previstoIn();
    /** Riferimento normativo o motivazione del campo. */
    String fonte() default "";
    boolean multilinea() default false;
    /** Fatto che, una volta trasmesso, non puo' cambiare nei documenti successivi (coerenza fra invii). */
    boolean bloccatoDopoInvio() default false;
}
