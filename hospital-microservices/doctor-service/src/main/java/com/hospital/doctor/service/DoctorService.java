package com.hospital.doctor.service;

import com.hospital.common.exception.ConflictException;
import com.hospital.common.exception.ResourceNotFoundException;
import com.hospital.doctor.dto.DoctorRequest;
import com.hospital.doctor.model.Doctor;
import com.hospital.doctor.repository.DoctorRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DoctorService {

    private final DoctorRepository repository;

    public DoctorService(DoctorRepository repository) {
        this.repository = repository;
    }

    public List<Doctor> findAll(String location, String hospital) {
        if (hospital != null && !hospital.isBlank()) {
            return repository.findByHospitalIgnoreCase(hospital);
        }
        if (location != null && !location.isBlank()) {
            return repository.findByLocationIgnoreCase(location);
        }
        return repository.findAll();
    }

    public Doctor findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Doctor with id " + id + " not found"));
    }

    /** Used by patient-service (through Feign) to verify the doctor of an appointment. */
    public Doctor lookup(String name, String hospital) {
        return repository.findByNameIgnoreCaseAndHospitalIgnoreCase(name, hospital)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Doctor '" + name + "' not found at '" + hospital + "'"));
    }

    public Doctor create(DoctorRequest r) {
        if (repository.existsByNameIgnoreCaseAndHospitalIgnoreCase(r.name(), r.hospital())) {
            throw new ConflictException("Doctor '" + r.name() + "' already exists at '" + r.hospital() + "'");
        }
        return repository.save(new Doctor(r.name().trim(), r.specialization().trim(), r.hospital().trim(),
                r.location().trim(), r.rating(), r.waitTime()));
    }

    public Doctor update(Long id, DoctorRequest r) {
        Doctor d = findById(id);
        d.setName(r.name().trim());
        d.setSpecialization(r.specialization().trim());
        d.setHospital(r.hospital().trim());
        d.setLocation(r.location().trim());
        d.setRating(r.rating());
        d.setWaitTime(r.waitTime());
        return repository.save(d);
    }

    public void delete(Long id) {
        repository.delete(findById(id));
    }
}
