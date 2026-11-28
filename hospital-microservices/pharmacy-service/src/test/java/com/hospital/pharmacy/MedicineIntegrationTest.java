package com.hospital.pharmacy;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.common.security.JwtUtil;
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

@SpringBootTest
@AutoConfigureMockMvc
class MedicineIntegrationTest {

    @Autowired
    private MockMvc mvc;
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private ObjectMapper mapper;

    private String bearer(String role) {
        return "Bearer " + jwtUtil.generateToken(1L, "Tester", role.toLowerCase() + "@vhms.com", role);
    }

    private long createMedicine(int qty) throws Exception {
        String body = "{\"name\":\"Med-" + UUID.randomUUID() + "\",\"quantity\":" + qty + ",\"price\":3.5}";
        String res = mvc.perform(post("/api/medicines").header("Authorization", bearer("PHARMACIST"))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(res).get("id").asLong();
    }

    @Test
    void list_asPharmacist_returnsSeededStock() throws Exception {
        mvc.perform(get("/api/medicines").header("Authorization", bearer("PHARMACIST")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(5))));
    }

    @Test
    void list_asDoctor_isAllowed_asPatient_isForbidden() throws Exception {
        mvc.perform(get("/api/medicines").header("Authorization", bearer("DOCTOR"))).andExpect(status().isOk());
        mvc.perform(get("/api/medicines").header("Authorization", bearer("PATIENT"))).andExpect(status().isForbidden());
    }

    @Test
    void list_withoutToken_returns401() throws Exception {
        mvc.perform(get("/api/medicines")).andExpect(status().isUnauthorized());
    }

    @Test
    void lowStock_returnsOnlyMedicinesBelowThreshold() throws Exception {
        mvc.perform(get("/api/medicines/low-stock").param("threshold", "10")
                        .header("Authorization", bearer("PHARMACIST")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].quantity", everyItem(lessThanOrEqualTo(10))));
    }

    @Test
    void create_invalidPayload_returns400() throws Exception {
        mvc.perform(post("/api/medicines").header("Authorization", bearer("PHARMACIST"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"\",\"quantity\":-5}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name", notNullValue()))
                .andExpect(jsonPath("$.errors.quantity", notNullValue()));
    }

    @Test
    void create_asDoctor_returns403() throws Exception {
        mvc.perform(post("/api/medicines").header("Authorization", bearer("DOCTOR"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\":\"X\",\"quantity\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void dispense_reducesStock_andFailsWhenInsufficient() throws Exception {
        long id = createMedicine(10);
        String token = bearer("PHARMACIST");

        mvc.perform(post("/api/medicines/" + id + "/dispense").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantity", is(6)));

        mvc.perform(post("/api/medicines/" + id + "/dispense").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":50}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("Insufficient stock")));
    }

    @Test
    void dispense_zeroQuantity_returns400() throws Exception {
        long id = createMedicine(10);
        mvc.perform(post("/api/medicines/" + id + "/dispense").header("Authorization", bearer("PHARMACIST"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":0}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void dispense_asAdmin_returns403() throws Exception {
        long id = createMedicine(10);
        mvc.perform(post("/api/medicines/" + id + "/dispense").header("Authorization", bearer("ADMIN"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\":1}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void get_unknownId_returns404() throws Exception {
        mvc.perform(get("/api/medicines/123456").header("Authorization", bearer("PHARMACIST")))
                .andExpect(status().isNotFound());
    }

    @Test
    void delete_asPharmacist_returns403_asAdmin_returns204() throws Exception {
        long id = createMedicine(3);
        mvc.perform(delete("/api/medicines/" + id).header("Authorization", bearer("PHARMACIST")))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/medicines/" + id).header("Authorization", bearer("ADMIN")))
                .andExpect(status().isNoContent());
    }
}
