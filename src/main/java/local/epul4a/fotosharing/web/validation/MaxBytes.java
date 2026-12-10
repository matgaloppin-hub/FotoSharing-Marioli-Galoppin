package local.epul4a.fotosharing.web.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** La valeur, encodée en UTF-8, ne doit pas dépasser {@code value} octets. */
@Documented
@Constraint(validatedBy = MaxBytesValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface MaxBytes {

    int value();

    String message() default "Trop long (maximum {value} octets)";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}