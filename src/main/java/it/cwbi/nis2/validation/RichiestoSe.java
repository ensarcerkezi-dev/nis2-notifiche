package it.cwbi.nis2.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Obbligatorieta' condizionale: il campo {@link #campo()} e' richiesto se il campo
 * {@link #se()} assume il valore {@link #valore()}. Vincolo di classe ripetibile.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Repeatable(RichiestoSe.List.class)
@Constraint(validatedBy = RichiestoSeValidator.class)
public @interface RichiestoSe {
    String campo();
    String se();
    String valore();
    String message() default "campo obbligatorio quando {se} = {valore}";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    @interface List {
        RichiestoSe[] value();
    }
}
