package com.hospital.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Integration tests: real Spring context + security filter chain + H2 database. */
@SpringBootTest
@AutoConfigureMockMvc
class AuthIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private ObjectMapper mapper;

    private String json(String name, String email, String password, String role) {
        return """
               {"name":"%s","email":"%s","password":"%s","role":"%s"}
               """.formatted(name, email, password, role);
    }

    private String loginBody(String email, String password) {
        return """
               {"email":"%s","password":"%s"}
               """.formatted(email, password);
    }

    private String tokenFor(String email, String password) throws Exception {
        String body = mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(email, password)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("token").asText();
    }

    // ================= SIGNUP =================
    @Test
    void signup_validRequest_returns201() throws Exception {
        String email = "p" + UUID.randomUUID() + "@vhms.com";
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content(json("New Patient", email, "secret1", "PATIENT")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email", is(email)))
                .andExpect(jsonPath("$.role", is("PATIENT")))
                .andExpect(jsonPath("$.password").doesNotExist());
    }

    @Test
    void signup_duplicateEmail_returns409() throws Exception {
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content(json("Dup", "admin@vhms.com", "secret1", "PATIENT")))
                .andExpect(status().isConflict());
    }

    @Test
    void signup_invalidEmail_returns400WithFieldError() throws Exception {
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content(json("Bad", "not-an-email", "secret1", "PATIENT")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email", notNullValue()));
    }

    @Test
    void signup_shortPassword_returns400() throws Exception {
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content(json("Bad", "short@vhms.com", "123", "PATIENT")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password", notNullValue()));
    }

    @Test
    void signup_asAdmin_returns400() throws Exception {
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content(json("Evil", "evil@vhms.com", "secret1", "ADMIN")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void signup_malformedJson_returns400() throws Exception {
        mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON).content("{oops"))
                .andExpect(status().isBadRequest());
    }

    // ================= LOGIN =================
    @Test
    void login_validCredentials_returnsJwtAndUser() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("admin@vhms.com", "Admin@123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", not(emptyString())))
                .andExpect(jsonPath("$.tokenType", is("Bearer")))
                .andExpect(jsonPath("$.user.role", is("ADMIN")));
    }

    @Test
    void login_wrongPassword_returns401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("admin@vhms.com", "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Invalid email or password")));
    }

    @Test
    void login_unknownUser_returns401() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("ghost@vhms.com", "whatever1")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void login_wrongPortal_returns403() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"patient@vhms.com\",\"password\":\"Patient@123\",\"role\":\"admin\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void login_missingFields_returns400() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    // ================= PROTECTED ENDPOINTS =================
    @Test
    void me_withoutToken_returns401() throws Exception {
        mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void me_withValidToken_returnsProfile() throws Exception {
        String token = tokenFor("doctor@vhms.com", "Doctor@123");

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", is("doctor@vhms.com")))
                .andExpect(jsonPath("$.role", is("DOCTOR")));
    }

    @Test
    void me_withTamperedToken_returns401() throws Exception {
        String token = tokenFor("doctor@vhms.com", "Doctor@123");

        mvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token + "x"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", is("Invalid token")));
    }

    // ================= ROLE BASED ACCESS =================
    @Test
    void adminUsers_asPatient_returns403() throws Exception {
        String token = tokenFor("patient@vhms.com", "Patient@123");

        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminUsers_withoutToken_returns401() throws Exception {
        mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
    }

    @Test
    void adminUsers_asAdmin_returnsList() throws Exception {
        String token = tokenFor("admin@vhms.com", "Admin@123");

        mvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))))
                .andExpect(jsonPath("$[0].password").doesNotExist());
    }

    @Test
    void adminDeleteUser_asAdmin_returns204_thenUserIsGone() throws Exception {
        String email = "del" + UUID.randomUUID() + "@vhms.com";
        String created = mvc.perform(post("/api/auth/signup").contentType(MediaType.APPLICATION_JSON)
                        .content(json("To Delete", email, "secret1", "PHARMACIST")))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(created).get("id").asLong();
        String adminToken = tokenFor("admin@vhms.com", "Admin@123");

        mvc.perform(delete("/api/admin/users/" + id).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/api/admin/users/" + id).header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminDeleteUser_asDoctor_returns403() throws Exception {
        String token = tokenFor("doctor@vhms.com", "Doctor@123");

        mvc.perform(delete("/api/admin/users/1").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }
}
