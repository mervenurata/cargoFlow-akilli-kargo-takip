package com.cargoflow.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = TurkishPlateValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface TurkishPlate {
    String message() default "Lütfen geçerli bir Türkiye araç plakası giriniz (Örn: 06 CF 123).";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
