package com.hospital.patient.service;

import com.hospital.common.exception.*;
import com.hospital.patient.client.DoctorClient;
import com.hospital.patient.dto.PatientRequest;
import com.hospital.patient.model.Patient;
import com.hospital.patient.repository.PatientRepository;
import feign.FeignException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
public class PatientService {

    public static final Set<String> ALLOWED_STATUSES =
            Set.of("Upcoming", "Live", "Completed", "Postponed", "Emergency", "Cancelled");

    private final PatientRepository repository;
    private final DoctorClient doctorClient;

    public PatientService(PatientRepository repository, DoctorClient doctorClient) {
        this.repository = repository;
        this.doctorClient = doctorClient;
    }

    public Patient book(PatientRequest r, String bookedBy) {
        verifyDoctorExists(r.doctor(), r.hospital());

        if (repository.existsByDoctorAndHospitalAndDateAndTimeAndStatusNot(
                r.doctor(), r.hospital(), r.date(), r.time(), "Cancelled")) {
            throw new ConflictException(r.doctor() + " is already booked on " + r.date() + " at " + r.time());
        }

        Patient p = new Patient();
        p.setName(r.name().trim());
        p.setAge(r.age());
        p.setGender(r.gender());
        p.setBloodGroup(r.bloodGroup());
        p.setPhone(r.phone());
        p.setEmail(r.email());
        p.setLocation(r.location());
        p.setHospital(r.hospital());
        p.setDoctor(r.doctor());
        p.setDate(r.date());
        p.setTime(r.time());
        p.setInsurance(r.insurance());
        p.setSymptoms(r.symptoms());
        p.setEmergency(r.emergency());
        p.setStatus(r.emergency() ? Patient.STATUS_EMERGENCY : Patient.STATUS_UPCOMING);
        p.setBookedBy(bookedBy);
        return repository.save(p);
    }

    /** Inter-service call with proper error translation. */
    private void verifyDoctorExists(String doctor, String hospital) {
        try {
            doctorClient.lookup(doctor, hospital);
        } catch (FeignException.NotFound e) {
            throw new BadRequestException("Doctor '" + doctor + "' is not available at '" + hospital + "'");
        } catch (FeignException.Unauthorized | FeignException.Forbidden e) {
            throw new ServiceUnavailableException("doctor-service rejected the request credentials");
        } catch (FeignException e) {
            // connection refused, timeout, no instance registered in Eureka, 5xx ...
            throw new ServiceUnavailableException("doctor-service is currently unavailable, please try again later");
        }
    }

    public List<Patient> findAll() {
        return repository.findAll();
    }

    public List<Patient> findMine(String email) {
        return repository.findByBookedByIgnoreCaseOrderByIdDesc(email);
    }

    public Patient findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment with id " + id + " not found"));
    }

    public Patient updateStatus(Long id, String status) {
        if (!ALLOWED_STATUSES.contains(status)) {
            throw new BadRequestException("Invalid status '" + status + "'. Allowed: " + ALLOWED_STATUSES);
        }
        Patient p = findById(id);
        p.setStatus(status);
        return repository.save(p);
    }

    public void delete(Long id) {
        repository.delete(findById(id));
    }
}
