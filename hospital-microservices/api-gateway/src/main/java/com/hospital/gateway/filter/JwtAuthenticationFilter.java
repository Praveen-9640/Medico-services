package com.hospital.gateway.filter;

import com.hospital.common.security.JwtUtil;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;

/**
 * Runs before every routed request:
 *  1. public endpoints (login/signup) pass through,
 *  2. everything else needs a valid, non expired JWT  -> otherwise 401,
 *  3. role is checked against {@link RoleRules}         -> otherwise 403,
 *  4. trusted X-User-Email / X-User-Role headers are set for downstream services
 *     (any such header sent by the client is removed first, so it cannot be spoofed).
 */
@Component
public class JwtAuthenticationFilter implements GlobalFilter, Ordered {

    public static final String USER_EMAIL_HEADER = "X-User-Email";
    public static final String USER_ROLE_HEADER = "X-User-Role";

    private static final List<String> PUBLIC_PATHS = List.of("/api/auth/login", "/api/auth/signup");

    private final JwtUtil jwtUtil;

    public JwtAuthenticationFilter(JwtUtil jwtUtil) {
        this.jwtUtil = jwtUtil;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest request = exchange.getRequest();
        String path = request.getURI().getPath();

        if (HttpMethod.OPTIONS.equals(request.getMethod()) || PUBLIC_PATHS.contains(path)) {
            return chain.filter(withoutIdentityHeaders(exchange));
        }

        String authHeader = request.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, "Missing or malformed Authorization header");
        }

        Claims claims;
        try {
            claims = jwtUtil.parseToken(authHeader.substring(7));
        } catch (ExpiredJwtException e) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, "Token has expired, please login again");
        } catch (JwtException | IllegalArgumentException e) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, "Invalid token");
        }

        String role = claims.get(JwtUtil.ROLE_CLAIM, String.class);
        if (!RoleRules.isAllowed(path, request.getMethod(), role)) {
            return reject(exchange, HttpStatus.FORBIDDEN, "Role " + role + " is not allowed to access " + path);
        }

        ServerHttpRequest mutated = request.mutate().headers(h -> {
            h.remove(USER_EMAIL_HEADER);
            h.remove(USER_ROLE_HEADER);
            h.add(USER_EMAIL_HEADER, claims.getSubject());
            h.add(USER_ROLE_HEADER, role);
        }).build();
        return chain.filter(exchange.mutate().request(mutated).build());
    }

    private ServerWebExchange withoutIdentityHeaders(ServerWebExchange exchange) {
        ServerHttpRequest cleaned = exchange.getRequest().mutate().headers(h -> {
            h.remove(USER_EMAIL_HEADER);
            h.remove(USER_ROLE_HEADER);
        }).build();
        return exchange.mutate().request(cleaned).build();
    }

    private Mono<Void> reject(ServerWebExchange exchange, HttpStatus status, String message) {
        ServerHttpResponse response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(MediaType.APPLICATION_JSON);

        String json = "{\"timestamp\":\"" + Instant.now() + "\","
                + "\"status\":" + status.value() + ","
                + "\"error\":\"" + status.getReasonPhrase() + "\","
                + "\"message\":\"" + escape(message) + "\","
                + "\"path\":\"" + escape(exchange.getRequest().getURI().getPath()) + "\"}";
        DataBuffer buffer = response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
        return response.writeWith(Mono.just(buffer));
    }

    private String escape(String s) {
        return s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    @Override
    public int getOrder() {
        return -100;   // before routing / load balancing filters
    }
}
