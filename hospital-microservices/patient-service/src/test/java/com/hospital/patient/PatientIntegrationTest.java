package com.hospital.patient;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.common.security.JwtUtil;
import com.hospital.patient.client.DoctorClient;
import com.hospital.patient.dto.DoctorDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Full stack (security + validation + JPA/H2). Only the remote doctor-service is mocked. */
@SpringBootTest
@AutoConfigureMockMvc
class PatientIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private DoctorClient doctorClient;

    @BeforeEach
    void doctorExists() {
        when(doctorClient.lookup(anyString(), anyString()))
                .thenReturn(new DoctorDto(1L, "Dr. Ramesh", "Cardiologist", "Apollo Hospital", "Hyderabad", 4.8, "20 mins"));
    }

    private String bearer(String email, String role) {
        return "Bearer " + jwtUtil.generateToken(1L, "Tester", email, role);
    }

    private String body(String name, String time) {
        return """
               {"name":"%s","age":30,"gender":"Male","bloodGroup":"O+","phone":"9876543210",
                "email":"","location":"Hyderabad","hospital":"Apollo Hospital","doctor":"Dr. Ramesh",
                "date":"2026-11-05","time":"%s","insurance":"None","symptoms":"Fever","emergency":false}
               """.formatted(name, time);
    }

    // ---------- positive ----------
    @Test
    void book_asPatient_returns201AndStoresBookedBy() throws Exception {
        mvc.perform(post("/api/patients").header("Authorization", bearer("pat1@vhms.com", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(body("Pat One", "09:00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.status", is("Upcoming")))
                .andExpect(jsonPath("$.bookedBy", is("pat1@vhms.com")));
    }

    @Test
    void myAppointments_returnsOnlyOwnBookings() throws Exception {
        mvc.perform(post("/api/patients").header("Authorization", bearer("owner@vhms.com", "PATIENT"))
                .contentType(MediaType.APPLICATION_JSON).content(body("Owner", "09:30"))).andExpect(status().isCreated());

        mvc.perform(get("/api/patients/my").header("Authorization", bearer("owner@vhms.com", "PATIENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].bookedBy", is("owner@vhms.com")));

        mvc.perform(get("/api/patients/my").header("Authorization", bearer("someone-else@vhms.com", "PATIENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void doctor_canListAllAndUpdateStatus() throws Exception {
        String created = mvc.perform(post("/api/patients").header("Authorization", bearer("p2@vhms.com", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(body("Pat Two", "10:00")))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(created).get("id").asLong();
        String doctorToken = bearer("doc@vhms.com", "DOCTOR");

        mvc.perform(get("/api/patients").header("Authorization", doctorToken))
                .andExpect(status().isOk());

        mvc.perform(patch("/api/patients/" + id + "/status").header("Authorization", doctorToken)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"Completed\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", is("Completed")));
    }

    // ---------- negative: validation ----------
    @Test
    void book_missingName_returns400WithFieldErrors() throws Exception {
        mvc.perform(post("/api/patients").header("Authorization", bearer("pat1@vhms.com", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(body("", "11:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name", notNullValue()));
    }

    @Test
    void book_invalidPhone_returns400() throws Exception {
        mvc.perform(post("/api/patients").header("Authorization", bearer("pat1@vhms.com", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Bad Phone", "11:15").replace("9876543210", "abc")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.phone", notNullValue()));
    }

    @Test
    void book_negativeAge_returns400() throws Exception {
        mvc.perform(post("/api/patients").header("Authorization", bearer("pat1@vhms.com", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("Neg Age", "11:20").replace("\"age\":30", "\"age\":-4")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.age", notNullValue()));
    }

    @Test
    void book_sameSlotTwice_returns409() throws Exception {
        String token = bearer("pat1@vhms.com", "PATIENT");
        mvc.perform(post("/api/patients").header("Authorization", token)
                .contentType(MediaType.APPLICATION_JSON).content(body("First", "15:00"))).andExpect(status().isCreated());

        mvc.perform(post("/api/patients").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content(body("Second", "15:00")))
                .andExpect(status().isConflict());
    }

    // ---------- negative: inter-service failures ----------
    @Test
    void book_whenDoctorDoesNotExist_returns400() throws Exception {
        when(doctorClient.lookup(anyString(), anyString())).thenThrow(
                feign.FeignException.errorStatus("lookup", feign.Response.builder().status(404).reason("nf")
                        .request(feign.Request.create(feign.Request.HttpMethod.GET, "http://doctor-service/x",
                                java.util.Collections.emptyMap(), null, java.nio.charset.StandardCharsets.UTF_8,
                                new feign.RequestTemplate()))
                        .headers(java.util.Collections.emptyMap()).build()));

        mvc.perform(post("/api/patients").header("Authorization", bearer("pat1@vhms.com", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(body("Ghost Doc", "16:00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("not available")));
    }

    // ---------- negative: security ----------
    @Test
    void book_withoutToken_returns401() throws Exception {
        mvc.perform(post("/api/patients").contentType(MediaType.APPLICATION_JSON).content(body("No Token", "12:00")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void book_asPharmacist_returns403() throws Exception {
        mvc.perform(post("/api/patients").header("Authorization", bearer("ph@vhms.com", "PHARMACIST"))
                        .contentType(MediaType.APPLICATION_JSON).content(body("Wrong Role", "12:30")))
                .andExpect(status().isForbidden());
    }

    @Test
    void listAll_asPatient_returns403() throws Exception {
        mvc.perform(get("/api/patients").header("Authorization", bearer("pat1@vhms.com", "PATIENT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateStatus_asPatient_returns403() throws Exception {
        mvc.perform(patch("/api/patients/1/status").header("Authorization", bearer("pat1@vhms.com", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"Completed\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void updateStatus_invalidValue_returns400() throws Exception {
        String created = mvc.perform(post("/api/patients").header("Authorization", bearer("p3@vhms.com", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(body("Pat Three", "13:00")))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(created).get("id").asLong();

        mvc.perform(patch("/api/patients/" + id + "/status").header("Authorization", bearer("doc@vhms.com", "DOCTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"Flying\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getById_ofAnotherPatientsAppointment_returns403() throws Exception {
        String created = mvc.perform(post("/api/patients").header("Authorization", bearer("alice@vhms.com", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(body("Alice", "13:30")))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(created).get("id").asLong();

        mvc.perform(get("/api/patients/" + id).header("Authorization", bearer("bob@vhms.com", "PATIENT")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/patients/" + id).header("Authorization", bearer("alice@vhms.com", "PATIENT")))
                .andExpect(status().isOk());
    }

    @Test
    void getById_unknownId_returns404() throws Exception {
        mvc.perform(get("/api/patients/987654").header("Authorization", bearer("doc@vhms.com", "DOCTOR")))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_asDoctor_returns403_asAdmin_returns204() throws Exception {
        String created = mvc.perform(post("/api/patients").header("Authorization", bearer("p4@vhms.com", "PATIENT"))
                        .contentType(MediaType.APPLICATION_JSON).content(body("Pat Four", "14:00")))
                .andReturn().getResponse().getContentAsString();
        long id = mapper.readTree(created).get("id").asLong();

        mvc.perform(delete("/api/patients/" + id).header("Authorization", bearer("doc@vhms.com", "DOCTOR")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/patients/" + id).header("Authorization", bearer("admin@vhms.com", "ADMIN")))
                .andExpect(status().isNoContent());
    }
}
