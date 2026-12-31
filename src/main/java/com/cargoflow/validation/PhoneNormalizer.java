package com.cargoflow.validation;

import java.util.regex.Pattern;

/**
 * Türkiye cep telefonu numaralarını 5XX-XXX-XXXX standart formatına dönüştürür ve doğrular.
 * +90 veya 0 ile başlayan geçerli numaraları otomatik temizler.
 */
public final class PhoneNormalizer {

    private static final Pattern STANDARD_PATTERN = Pattern.compile("^5[0-9]{2}-[0-9]{3}-[0-9]{4}$");

    private PhoneNormalizer() {}

    public static String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        String digits = raw.replaceAll("[^0-9]", "");
        if (digits.startsWith("90") && digits.length() == 12) {
            digits = digits.substring(2);
        } else if (digits.startsWith("0") && digits.length() == 11) {
            digits = digits.substring(1);
        }
        if (digits.length() == 10 && digits.startsWith("5")) {
            return digits.substring(0, 3) + "-" + digits.substring(3, 6) + "-" + digits.substring(6, 10);
        }
        return raw.trim();
    }

    public static boolean isValid(String raw) {
        String normalized = normalize(raw);
        return normalized != null && STANDARD_PATTERN.matcher(normalized).matches();
    }
}
