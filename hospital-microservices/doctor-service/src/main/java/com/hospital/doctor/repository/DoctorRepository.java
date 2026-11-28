package com.hospital.doctor.repository;

import com.hospital.doctor.model.Doctor;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {
    List<Doctor> findByLocationIgnoreCase(String location);
    List<Doctor> findByHospitalIgnoreCase(String hospital);
    Optional<Doctor> findByNameIgnoreCaseAndHospitalIgnoreCase(String name, String hospital);
    boolean existsByNameIgnoreCaseAndHospitalIgnoreCase(String name, String hospital);
}
