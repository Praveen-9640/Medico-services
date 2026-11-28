package com.hospital.doctor;

import com.hospital.common.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class DoctorIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JwtUtil jwtUtil;

    private String bearer(String role) {
        return "Bearer " + jwtUtil.generateToken(1L, "Tester", role.toLowerCase() + "@vhms.com", role);
    }

    private static final String VALID_DOCTOR = """
            {"name":"Dr. Meena","specialization":"Pediatrician","hospital":"Apollo Hospital",
             "location":"Hyderabad","rating":4.4,"waitTime":"10 mins"}
            """;

    @Test
    void listDoctors_asPatient_returnsSeededDoctors() throws Exception {
        mvc.perform(get("/api/doctors").header("Authorization", bearer("PATIENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))));
    }

    @Test
    void listDoctors_filterByLocation() throws Exception {
        mvc.perform(get("/api/doctors").param("location", "Vijayawada")
                        .header("Authorization", bearer("PATIENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name", is("Dr. Suresh")));
    }

    @Test
    void listDoctors_withoutToken_returns401() throws Exception {
        mvc.perform(get("/api/doctors")).andExpect(status().isUnauthorized());
    }

    @Test
    void lookup_existingDoctor_returnsIt() throws Exception {
        mvc.perform(get("/api/doctors/lookup").param("name", "Dr. Ramesh").param("hospital", "Apollo Hospital")
                        .header("Authorization", bearer("PATIENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.specialization", is("Cardiologist")));
    }

    @Test
    void lookup_unknownDoctor_returns404() throws Exception {
        mvc.perform(get("/api/doctors/lookup").param("name", "Dr. Nobody").param("hospital", "Apollo Hospital")
                        .header("Authorization", bearer("PATIENT")))
                .andExpect(status().isNotFound());
    }

    @Test
    void createDoctor_asAdmin_returns201() throws Exception {
        mvc.perform(post("/api/doctors").header("Authorization", bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_DOCTOR))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name", is("Dr. Meena")));
    }

    @Test
    void createDoctor_asPatient_returns403() throws Exception {
        mvc.perform(post("/api/doctors").header("Authorization", bearer("PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_DOCTOR))
                .andExpect(status().isForbidden());
    }

    @Test
    void createDoctor_missingFields_returns400() throws Exception {
        mvc.perform(post("/api/doctors").header("Authorization", bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name", notNullValue()))
                .andExpect(jsonPath("$.errors.specialization", notNullValue()));
    }

    @Test
    void createDoctor_ratingAboveFive_returns400() throws Exception {
        String body = VALID_DOCTOR.replace("4.4", "9.5").replace("Dr. Meena", "Dr. Rating");
        mvc.perform(post("/api/doctors").header("Authorization", bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.rating", notNullValue()));
    }

    @Test
    void createDoctor_duplicate_returns409() throws Exception {
        String body = VALID_DOCTOR.replace("Dr. Meena", "Dr. Dup");
        mvc.perform(post("/api/doctors").header("Authorization", bearer("ADMIN"))
                .contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isCreated());
        mvc.perform(post("/api/doctors").header("Authorization", bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void getDoctor_unknownId_returns404() throws Exception {
        mvc.perform(get("/api/doctors/99999").header("Authorization", bearer("DOCTOR")))
                .andExpect(status().isNotFound());
    }

    @Test
    void deleteDoctor_asDoctorRole_returns403() throws Exception {
        mvc.perform(delete("/api/doctors/1").header("Authorization", bearer("DOCTOR")))
                .andExpect(status().isForbidden());
    }

    @Test
    void expiredToken_returns401() throws Exception {
        String expired = new JwtUtil("unit-test-secret-key-that-is-at-least-32-chars!!", -5000)
                .generateToken(1L, "T", "t@vhms.com", "ADMIN");
        mvc.perform(get("/api/doctors").header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message", containsString("expired")));
    }
}
