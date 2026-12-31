package com.cargoflow.config;

import com.cargoflow.security.CargoFlowUserDetailsService;
import com.cargoflow.security.RoleBasedAuthenticationSuccessHandler;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Spring Security kimlik doğrulama ve rol bazlı yetkilendirme yapılandırması.
 * Tüm kritik yollar backend seviyesinde rol kontrolü ile korunur.
 */
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final CargoFlowUserDetailsService userDetailsService;
    private final RoleBasedAuthenticationSuccessHandler successHandler;

    public SecurityConfig(CargoFlowUserDetailsService userDetailsService,
                          RoleBasedAuthenticationSuccessHandler successHandler) {
        this.userDetailsService = userDetailsService;
        this.successHandler = successHandler;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
            .authenticationProvider(authenticationProvider())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(
                    "/", "/giris", "/kayit", "/takip", "/takip/**",
                    "/css/**", "/js/**", "/images/**", "/animations/**", "/vendor/**",
                    "/favicon.svg", "/error"
                ).permitAll()
                .requestMatchers("/admin/**", "/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/kurye/**").hasRole("KURYE")
                .requestMatchers("/musteri/**").hasRole("MUSTERI")
                .requestMatchers("/api/**").authenticated()
                .anyRequest().authenticated()
            )
            .formLogin(form -> form
                .loginPage("/giris")
                .loginProcessingUrl("/giris")
                .usernameParameter("email")
                .passwordParameter("sifre")
                .successHandler(successHandler)
                .failureUrl("/giris?hata=true")
                .permitAll()
            )
            .logout(logout -> logout
                .logoutUrl("/cikis")
                .logoutSuccessUrl("/giris?cikis=true")
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )
            .exceptionHandling(ex -> ex
                .accessDeniedPage("/yetkisiz")
            );

        return http.build();
    }
}
