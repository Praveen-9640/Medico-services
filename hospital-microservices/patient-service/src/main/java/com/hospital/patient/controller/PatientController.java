package com.hospital.patient.controller;

import com.hospital.common.exception.ForbiddenException;
import com.hospital.patient.dto.PatientRequest;
import com.hospital.patient.dto.StatusUpdateRequest;
import com.hospital.patient.model.Patient;
import com.hospital.patient.service.PatientService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService service;

    public PatientController(PatientService service) {
        this.service = service;
    }

    /** Book an appointment (patient books for self; admin may book on behalf). */
    @PostMapping
    @PreAuthorize("hasAnyRole('PATIENT','ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public Patient book(@Valid @RequestBody PatientRequest request, Authentication auth) {
        return service.book(request, auth.getName());
    }

    /** All appointments - staff only. */
    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','DOCTOR')")
    public List<Patient> all() {
        return service.findAll();
    }

    /** Appointments booked by the logged-in patient. */
    @GetMapping("/my")
    @PreAuthorize("hasRole('PATIENT')")
    public List<Patient> mine(Authentication auth) {
        return service.findMine(auth.getName());
    }

    @GetMapping("/{id}")
    public Patient get(@PathVariable Long id, Authentication auth) {
        Patient p = service.findById(id);
        boolean staff = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_DOCTOR"));
        if (!staff && !auth.getName().equalsIgnoreCase(p.getBookedBy())) {
            throw new ForbiddenException("You can only view your own appointments");
        }
        return p;
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAnyRole('DOCTOR','ADMIN')")
    public Patient updateStatus(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request) {
        return service.updateStatus(id, request.status());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
