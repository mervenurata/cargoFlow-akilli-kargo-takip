package com.cargoflow.security;

import com.cargoflow.exception.UnauthorizedAccessException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * Mevcut oturumdaki kullanıcı bilgilerine güvenli erişim sağlayan yardımcı sınıf.
 */
public final class SecurityUtils {

    private SecurityUtils() {}

    public static CargoFlowUserDetails getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CargoFlowUserDetails details) {
            return details;
        }
        throw new UnauthorizedAccessException("Bu işlem için oturum açmanız gerekmektedir.");
    }

    public static CargoFlowUserDetails getCurrentUserOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof CargoFlowUserDetails details) {
            return details;
        }
        return null;
    }
}
