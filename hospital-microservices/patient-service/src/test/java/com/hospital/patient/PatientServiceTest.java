package com.hospital.patient;

import com.hospital.common.exception.*;
import com.hospital.patient.client.DoctorClient;
import com.hospital.patient.dto.DoctorDto;
import com.hospital.patient.dto.PatientRequest;
import com.hospital.patient.model.Patient;
import com.hospital.patient.repository.PatientRepository;
import com.hospital.patient.service.PatientService;
import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Unit tests of the business rules; repository and the Feign client are mocked. */
@ExtendWith(MockitoExtension.class)
class PatientServiceTest {

    @Mock
    private PatientRepository repository;
    @Mock
    private DoctorClient doctorClient;

    private PatientService service;

    @BeforeEach
    void setUp() {
        service = new PatientService(repository, doctorClient);
    }

    private PatientRequest request(boolean emergency) {
        return new PatientRequest("Ravi", 30, "Male", "O+", "9876543210", "ravi@x.com", "Hyderabad",
                "Apollo Hospital", "Dr. Ramesh", "2026-11-05", "10:30", "None", "Chest pain", emergency);
    }

    private FeignException feign(int status) {
        Request req = Request.create(Request.HttpMethod.GET, "http://doctor-service/api/doctors/lookup",
                Collections.emptyMap(), null, StandardCharsets.UTF_8, new RequestTemplate());
        return FeignException.errorStatus("lookup", feign.Response.builder().status(status).reason("x")
                .request(req).headers(Collections.emptyMap()).build());
    }

    @Test
    void book_validRequest_savesWithUpcomingStatus() {
        when(doctorClient.lookup("Dr. Ramesh", "Apollo Hospital"))
                .thenReturn(new DoctorDto(1L, "Dr. Ramesh", "Cardiologist", "Apollo Hospital", "Hyderabad", 4.8, "20 mins"));
        when(repository.existsByDoctorAndHospitalAndDateAndTimeAndStatusNot(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(false);
        when(repository.save(any(Patient.class))).thenAnswer(i -> i.getArgument(0));

        Patient saved = service.book(request(false), "ravi@x.com");

        assertEquals("Upcoming", saved.getStatus());
        assertEquals("ravi@x.com", saved.getBookedBy());
    }

    @Test
    void book_emergency_setsEmergencyStatus() {
        when(repository.save(any(Patient.class))).thenAnswer(i -> i.getArgument(0));

        Patient saved = service.book(request(true), "ravi@x.com");

        assertEquals("Emergency", saved.getStatus());
    }

    @Test
    void book_doctorNotFoundInDoctorService_throwsBadRequest() {
        when(doctorClient.lookup(anyString(), anyString())).thenThrow(feign(404));

        assertThrows(BadRequestException.class, () -> service.book(request(false), "ravi@x.com"));
        verify(repository, never()).save(any());
    }

    @Test
    void book_doctorServiceDown_throwsServiceUnavailable() {
        when(doctorClient.lookup(anyString(), anyString())).thenThrow(feign(503));

        assertThrows(ServiceUnavailableException.class, () -> service.book(request(false), "ravi@x.com"));
        verify(repository, never()).save(any());
    }

    @Test
    void book_slotAlreadyTaken_throwsConflict() {
        when(repository.existsByDoctorAndHospitalAndDateAndTimeAndStatusNot(anyString(), anyString(), anyString(), anyString(), anyString()))
                .thenReturn(true);

        assertThrows(ConflictException.class, () -> service.book(request(false), "ravi@x.com"));
        verify(repository, never()).save(any());
    }

    @Test
    void updateStatus_invalidValue_throwsBadRequest() {
        assertThrows(BadRequestException.class, () -> service.updateStatus(1L, "Flying"));
    }

    @Test
    void updateStatus_validValue_persists() {
        Patient p = new Patient();
        p.setStatus("Upcoming");
        when(repository.findById(1L)).thenReturn(Optional.of(p));
        when(repository.save(p)).thenReturn(p);

        assertEquals("Completed", service.updateStatus(1L, "Completed").getStatus());
    }

    @Test
    void findById_missing_throwsNotFound() {
        when(repository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.findById(42L));
    }
}
