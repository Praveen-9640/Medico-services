package com.hospital.config;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ConfigServerApplicationTests {

    @Autowired
    private TestRestTemplate rest;

    @Test
    void servesConfigurationOfAuthService() {
        ResponseEntity<String> res = rest.getForEntity("/auth-service/default", String.class);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertTrue(res.getBody().contains("hospital_auth_db"));
    }

    @Test
    void servesSharedJwtConfigurationToEveryService() {
        ResponseEntity<String> res = rest.getForEntity("/api-gateway/default", String.class);

        assertEquals(HttpStatus.OK, res.getStatusCode());
        assertTrue(res.getBody().contains("app.jwt.secret"));
    }
}
