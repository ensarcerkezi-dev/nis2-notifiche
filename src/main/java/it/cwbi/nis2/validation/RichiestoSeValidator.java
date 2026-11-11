package it.cwbi.nis2.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Collection;
import java.util.Objects;
import org.springframework.beans.BeanWrapperImpl;

public class RichiestoSeValidator implements ConstraintValidator<RichiestoSe, Object> {

    private String campo;
    private String se;
    private String valore;
    private String message;

    @Override
    public void initialize(RichiestoSe annotation) {
        this.campo = annotation.campo();
        this.se = annotation.se();
        this.valore = annotation.valore();
        this.message = annotation.message();
    }

    @Override
    public boolean isValid(Object bean, ConstraintValidatorContext context) {
        if (bean == null) {
            return true;
        }
        BeanWrapperImpl wrapper = new BeanWrapperImpl(bean);
        Object trigger = wrapper.getPropertyValue(se);
        if (trigger == null || !Objects.equals(String.valueOf(trigger), valore)) {
            return true;
        }
        Object value = wrapper.getPropertyValue(campo);
        boolean present = value != null
                && !(value instanceof String s && s.isBlank())
                && !(value instanceof Collection<?> c && c.isEmpty());
        if (!present) {
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(message)
                    .addPropertyNode(campo)
                    .addConstraintViolation();
        }
        return present;
    }
}
