package com.libranet.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.libranet.dto.ApiResponse;
import com.libranet.security.CustomUserDetailsService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;
import org.springframework.security.web.authentication.logout.LogoutSuccessHandler;

import java.io.IOException;
import java.util.Map;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final ObjectMapper objectMapper;

    // ── Password Encoder ───────────────────────────────────────────────────
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    // ── Auth Provider ──────────────────────────────────────────────────────
    @Bean
    public DaoAuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    // ── Auth Manager ───────────────────────────────────────────────────────
    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    // ── Security Filter Chain ──────────────────────────────────────────────
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            // CSRF disabled — REST API consumed by same-origin JS
            .csrf(AbstractHttpConfigurer::disable)

            // Authorization rules
            .authorizeHttpRequests(auth -> auth
                // Static resources & login — open
                .requestMatchers("/", "/index.html", "/css/**", "/js/**", "/favicon.ico").permitAll()
                .requestMatchers("/api/auth/**").permitAll()

                // Books: GET for all authenticated; POST/PUT/DELETE for staff
                .requestMatchers(HttpMethod.GET, "/api/books/**").authenticated()
                .requestMatchers(HttpMethod.POST, "/api/books/**").hasAnyRole("ADMIN", "LIBRARIAN")
                .requestMatchers(HttpMethod.PUT, "/api/books/**").hasAnyRole("ADMIN", "LIBRARIAN")
                .requestMatchers(HttpMethod.DELETE, "/api/books/**").hasRole("ADMIN")

                // Members: admin only
                .requestMatchers("/api/members/**").hasRole("ADMIN")

                // Borrows: staff + own member records
                .requestMatchers(HttpMethod.GET, "/api/borrows/my").authenticated()
                .requestMatchers("/api/borrows/**").hasAnyRole("ADMIN", "LIBRARIAN")

                // Dashboard stats
                .requestMatchers("/api/dashboard/**").hasAnyRole("ADMIN", "LIBRARIAN")

                // Actuator
                .requestMatchers("/actuator/**").hasRole("ADMIN")

                .anyRequest().authenticated()
            )

            // Form login → JSON response handlers
            .formLogin(form -> form
                .loginProcessingUrl("/api/auth/login")
                .successHandler(loginSuccessHandler())
                .failureHandler(loginFailureHandler())
                .permitAll()
            )

            // Logout → JSON response
            .logout(logout -> logout
                .logoutUrl("/api/auth/logout")
                .logoutSuccessHandler(logoutSuccessHandler())
                .invalidateHttpSession(true)
                .deleteCookies("JSESSIONID")
                .permitAll()
            )

            // Custom 401 / 403 responses (JSON)
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint(this::sendUnauthorized)
                .accessDeniedHandler(this::sendForbidden)
            )

            .authenticationProvider(authenticationProvider());

        return http.build();
    }

    // ── Handlers ───────────────────────────────────────────────────────────

    private AuthenticationSuccessHandler loginSuccessHandler() {
        return (request, response, authentication) -> {
            String role = authentication.getAuthorities().iterator().next().getAuthority();
            sendJson(response, HttpStatus.OK,
                    ApiResponse.success(Map.of(
                            "username", authentication.getName(),
                            "role", role.replace("ROLE_", "")
                    ), "Login successful"));
        };
    }

    private AuthenticationFailureHandler loginFailureHandler() {
        return (request, response, exception) ->
                sendJson(response, HttpStatus.UNAUTHORIZED,
                        ApiResponse.error("Invalid username or password"));
    }

    private LogoutSuccessHandler logoutSuccessHandler() {
        return (request, response, authentication) ->
                sendJson(response, HttpStatus.OK,
                        ApiResponse.success(null, "Logged out successfully"));
    }

    private void sendUnauthorized(HttpServletRequest req, HttpServletResponse res,
                                  AuthenticationException ex) throws IOException {
        sendJson(res, HttpStatus.UNAUTHORIZED, ApiResponse.error("Authentication required"));
    }

    private void sendForbidden(HttpServletRequest req, HttpServletResponse res,
                               org.springframework.security.access.AccessDeniedException ex)
            throws IOException {
        sendJson(res, HttpStatus.FORBIDDEN,
                ApiResponse.error("You do not have permission to access this resource"));
    }

    private void sendJson(HttpServletResponse response, HttpStatus status, Object body)
            throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding("UTF-8");
        objectMapper.writeValue(response.getWriter(), body);
    }
}
