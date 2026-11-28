package com.hospital.common.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.common.exception.ApiError;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import java.io.IOException;

/**
 * Stateless JWT security shared by all servlet based services
 * (auth, doctor, patient, pharmacy). Picked up through component scanning
 * of the "com.hospital.common" package.
 */
@Configuration
@EnableMethodSecurity   // enables @PreAuthorize("hasRole('ADMIN')") etc.
public class CommonSecurityConfig {

    @Bean
    public JwtUtil jwtUtil(@Value("${app.jwt.secret}") String secret,
                           @Value("${app.jwt.expiration-ms:3600000}") long expirationMs) {
        return new JwtUtil(secret, expirationMs);
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   JwtUtil jwtUtil,
                                                   ObjectMapper mapper) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            .cors(cors -> cors.disable())   // CORS is handled once, at the API gateway
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/actuator/health/**", "/actuator/info").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/signup").permitAll()
                .anyRequest().authenticated())
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((request, response, e) -> {
                    Object reason = request.getAttribute(JwtAuthFilter.ERROR_ATTRIBUTE);
                    write(mapper, response, HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized",
                            reason != null ? reason.toString() : "Authentication token is missing",
                            request.getRequestURI());
                })
                .accessDeniedHandler((request, response, e) ->
                    write(mapper, response, HttpServletResponse.SC_FORBIDDEN, "Forbidden",
                            "You do not have permission to access this resource",
                            request.getRequestURI())))
            .addFilterBefore(new JwtAuthFilter(jwtUtil), UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private static void write(ObjectMapper mapper, HttpServletResponse response,
                              int status, String error, String message, String path) throws IOException {
        response.setStatus(status);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        mapper.writeValue(response.getOutputStream(), ApiError.of(status, error, message, path));
    }
}
