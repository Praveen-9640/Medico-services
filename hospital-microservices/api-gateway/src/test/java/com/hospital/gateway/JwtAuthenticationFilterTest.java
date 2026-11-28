package com.hospital.gateway;

import com.hospital.common.security.JwtUtil;
import com.hospital.gateway.filter.JwtAuthenticationFilter;
import org.junit.jupiter.api.Test;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests of the gateway security filter - no network, no Eureka. */
class JwtAuthenticationFilterTest {

    private static final String SECRET = "unit-test-secret-key-that-is-at-least-32-chars!!";

    private final JwtUtil jwtUtil = new JwtUtil(SECRET, 60_000);
    private final JwtAuthenticationFilter filter = new JwtAuthenticationFilter(jwtUtil);

    private final AtomicReference<ServerWebExchange> forwarded = new AtomicReference<>();
    private final GatewayFilterChain chain = ex -> {
        forwarded.set(ex);
        return Mono.empty();
    };

    private MockServerWebExchange exchange(MockServerHttpRequest.BaseBuilder<?> builder) {
        return MockServerWebExchange.from(builder.build());
    }

    private String token(String role) {
        return jwtUtil.generateToken(1L, "Tester", "tester@vhms.com", role);
    }

    @Test
    void publicLoginEndpoint_passesWithoutToken() {
        MockServerWebExchange ex = exchange(MockServerHttpRequest.post("/api/auth/login"));

        filter.filter(ex, chain).block();

        assertNotNull(forwarded.get());
    }

    @Test
    void publicEndpoint_stripsSpoofedIdentityHeaders() {
        MockServerWebExchange ex = exchange(MockServerHttpRequest.post("/api/auth/signup")
                .header("X-User-Role", "ADMIN"));

        filter.filter(ex, chain).block();

        assertNull(forwarded.get().getRequest().getHeaders().getFirst("X-User-Role"));
    }

    @Test
    void missingToken_returns401() {
        MockServerWebExchange ex = exchange(MockServerHttpRequest.get("/api/patients"));

        filter.filter(ex, chain).block();

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getResponse().getStatusCode());
        assertNull(forwarded.get());
        assertTrue(ex.getResponse().getBodyAsString().block().contains("Missing or malformed"));
    }

    @Test
    void invalidToken_returns401() {
        MockServerWebExchange ex = exchange(MockServerHttpRequest.get("/api/patients")
                .header("Authorization", "Bearer garbage.token.value"));

        filter.filter(ex, chain).block();

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getResponse().getStatusCode());
        assertNull(forwarded.get());
    }

    @Test
    void expiredToken_returns401() {
        String expired = new JwtUtil(SECRET, -5000).generateToken(1L, "T", "t@vhms.com", "ADMIN");
        MockServerWebExchange ex = exchange(MockServerHttpRequest.get("/api/patients")
                .header("Authorization", "Bearer " + expired));

        filter.filter(ex, chain).block();

        assertEquals(HttpStatus.UNAUTHORIZED, ex.getResponse().getStatusCode());
        assertTrue(ex.getResponse().getBodyAsString().block().contains("expired"));
    }

    @Test
    void validToken_isForwardedWithIdentityHeaders() {
        MockServerWebExchange ex = exchange(MockServerHttpRequest.get("/api/patients")
                .header("Authorization", "Bearer " + token("DOCTOR"))
                .header("X-User-Role", "ADMIN"));   // spoof attempt must be overwritten

        filter.filter(ex, chain).block();

        assertNotNull(forwarded.get());
        assertEquals("tester@vhms.com", forwarded.get().getRequest().getHeaders().getFirst("X-User-Email"));
        assertEquals("DOCTOR", forwarded.get().getRequest().getHeaders().getFirst("X-User-Role"));
    }

    @Test
    void adminRoute_withPatientRole_returns403() {
        MockServerWebExchange ex = exchange(MockServerHttpRequest.get("/api/admin/users")
                .header("Authorization", "Bearer " + token("PATIENT")));

        filter.filter(ex, chain).block();

        assertEquals(HttpStatus.FORBIDDEN, ex.getResponse().getStatusCode());
        assertNull(forwarded.get());
    }

    @Test
    void adminRoute_withAdminRole_isForwarded() {
        MockServerWebExchange ex = exchange(MockServerHttpRequest.get("/api/admin/users")
                .header("Authorization", "Bearer " + token("ADMIN")));

        filter.filter(ex, chain).block();

        assertNotNull(forwarded.get());
    }

    @Test
    void medicinesWrite_byDoctor_returns403_butReadIsAllowed() {
        MockServerWebExchange write = exchange(MockServerHttpRequest.post("/api/medicines")
                .header("Authorization", "Bearer " + token("DOCTOR")));
        filter.filter(write, chain).block();
        assertEquals(HttpStatus.FORBIDDEN, write.getResponse().getStatusCode());

        MockServerWebExchange read = exchange(MockServerHttpRequest.get("/api/medicines")
                .header("Authorization", "Bearer " + token("DOCTOR")));
        filter.filter(read, chain).block();
        assertNotNull(forwarded.get());
    }

    @Test
    void medicinesRead_byPatient_returns403() {
        MockServerWebExchange ex = exchange(MockServerHttpRequest.get("/api/medicines")
                .header("Authorization", "Bearer " + token("PATIENT")));

        filter.filter(ex, chain).block();

        assertEquals(HttpStatus.FORBIDDEN, ex.getResponse().getStatusCode());
    }
}
