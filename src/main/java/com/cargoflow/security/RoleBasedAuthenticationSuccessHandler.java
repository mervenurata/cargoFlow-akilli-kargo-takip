package com.cargoflow.security;

import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Giriş başarılı olduğunda kullanıcıyı rolüne uygun ana panele yönlendirir.
 */
@Component
public class RoleBasedAuthenticationSuccessHandler implements AuthenticationSuccessHandler {

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request,
                                        HttpServletResponse response,
                                        Authentication authentication) throws IOException, ServletException {
        String hedef = "/musteri/panel";
        if (authentication.getPrincipal() instanceof CargoFlowUserDetails user) {
            hedef = switch (user.getRol()) {
                case "ADMIN" -> "/admin/dashboard";
                case "KURYE" -> "/kurye/panel";
                default -> "/musteri/panel";
            };
        }
        response.sendRedirect(request.getContextPath() + hedef);
    }
}
