package com.cargoflow.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = TurkishPhoneValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface TurkishPhone {
    String message() default "Lütfen telefon numaranızı 532-123-4567 formatında giriniz.";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
