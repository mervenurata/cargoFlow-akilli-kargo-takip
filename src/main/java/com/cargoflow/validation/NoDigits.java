package com.cargoflow.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = NoDigitsValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface NoDigits {
    String message() default "Bu alan rakam içeremez.";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
