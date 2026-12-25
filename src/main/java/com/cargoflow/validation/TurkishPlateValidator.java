package com.cargoflow.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class TurkishPlateValidator implements ConstraintValidator<TurkishPlate, String> {

    private static final Pattern PLATE_PATTERN = Pattern.compile("^(0[1-9]|[1-7][0-9]|8[0-1]) [A-Z]{1,3} [0-9]{2,4}$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return false;
        }
        return PLATE_PATTERN.matcher(value.trim().toUpperCase().replaceAll("\\s+", " ")).matches();
    }
}
