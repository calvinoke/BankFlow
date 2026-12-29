package ug.bankflow.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import ug.bankflow.audit.service.FailureAuditLogService;
import ug.bankflow.auth.security.JwtAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private static final Logger log =
            LoggerFactory.getLogger(SecurityConfig.class);

    @Value("${app.cors.allowed-origin-patterns:http://localhost:*,http://127.0.0.1:*}")
    private String[] allowedOriginPatterns;

    private static final String[] PUBLIC_ENDPOINTS = {

            "/api/v1/health",
            "/actuator/health",

            "/swagger-ui/**",
            "/swagger-ui.html",
            "/v3/api-docs/**",

            "/api/v1/auth/register",
            "/api/v1/auth/login",
            "/api/v1/auth/refresh",
            "/api/v1/auth/logout",
            "/api/v1/auth/forgot-password",
            "/api/v1/auth/reset-password",
            "/api/v1/auth/verify-email",
            "/api/v1/auth/resend-verification"
    };

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration) throws Exception {

        return configuration.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {

        CorsConfiguration configuration = new CorsConfiguration();

        configuration.setAllowedOriginPatterns(
                java.util.Arrays.asList(allowedOriginPatterns));

        configuration.setAllowedMethods(
                java.util.List.of(
                        "GET",
                        "POST",
                        "PUT",
                        "PATCH",
                        "DELETE",
                        "OPTIONS"
                ));

        configuration.setAllowedHeaders(
                java.util.List.of(
                        "Authorization",
                        "Content-Type",
                        "Accept",
                        "Origin"
                ));

        configuration.setExposedHeaders(
                java.util.List.of("Authorization"));

        configuration.setAllowCredentials(false);

        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    public AuthenticationEntryPoint auditAuthenticationEntryPoint(
            FailureAuditLogService failureAuditLogService) {

        return (request, response, exception) -> {

            recordSecurityFailureSafely(
                    failureAuditLogService,
                    "SECURITY_AUTHENTICATION_FAILED",
                    request,
                    HttpStatus.UNAUTHORIZED);

            response.sendError(
                    HttpStatus.UNAUTHORIZED.value(),
                    "Unauthorized");
        };
    }

    @Bean
    public AccessDeniedHandler auditAccessDeniedHandler(
            FailureAuditLogService failureAuditLogService) {

        return (request, response, exception) -> {

            recordSecurityFailureSafely(
                    failureAuditLogService,
                    "SECURITY_ACCESS_DENIED",
                    request,
                    HttpStatus.FORBIDDEN);
            
            response.sendError(
                    HttpStatus.FORBIDDEN.value(),
                    "Access denied");
        };
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            AuthenticationEntryPoint auditAuthenticationEntryPoint,
            AccessDeniedHandler auditAccessDeniedHandler,
            CorsConfigurationSource corsConfigurationSource)
            throws Exception {

        http
            .csrf(csrf -> csrf.disable())

            .cors(cors ->
                    cors.configurationSource(corsConfigurationSource))

            .formLogin(form -> form.disable())
            .httpBasic(basic -> basic.disable())

            .sessionManagement(session ->
                    session.sessionCreationPolicy(
                            SessionCreationPolicy.STATELESS))

            .exceptionHandling(exceptions -> exceptions

                    .authenticationEntryPoint(
                            auditAuthenticationEntryPoint)

                    .accessDeniedHandler(
                            auditAccessDeniedHandler)
            )

            .authorizeHttpRequests(auth -> auth

                    .requestMatchers(PUBLIC_ENDPOINTS).permitAll()

                    .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                    .requestMatchers("/api/v1/admin/**").hasRole("ADMIN")

                    .requestMatchers("/api/v1/users/**").authenticated()

                    .anyRequest().authenticated()
            )

            .addFilterBefore(
                    jwtAuthenticationFilter,
                    UsernamePasswordAuthenticationFilter.class
            );

        return http.build();
    }

    private static void recordSecurityFailureSafely(
            FailureAuditLogService failureAuditLogService,
            String action,
            HttpServletRequest request,
            HttpStatus status) {

        Object errorUri = request.getAttribute(
                RequestDispatcher.ERROR_REQUEST_URI);

        String requestUri = errorUri instanceof String
                && !((String) errorUri).isBlank()
                        ? (String) errorUri
                        : request.getRequestURI();

        String description =
                "HTTP " + request.getMethod()
                + " request to " + requestUri
                + " was rejected with status "
                + status.value() + ".";

        try {

            failureAuditLogService.recordApiFailure(
                    action,
                    description);

        } catch (Exception exception) {

            log.error(
                    "Security failure audit could not be saved. "
                    + "Action: {}, Exception type: {}",
                    action,
                    exception.getClass().getSimpleName());
        }
    }
}
