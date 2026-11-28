package com.hospital.doctor.config;

import com.hospital.doctor.model.Doctor;
import com.hospital.doctor.repository.DoctorRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/** Seeds the doctors that the React booking form lists (only when the table is empty). */
@Component
public class DataInitializer implements CommandLineRunner {

    private final DoctorRepository repository;

    public DataInitializer(DoctorRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        repository.saveAll(List.of(
                new Doctor("Dr. Ramesh", "Cardiologist", "Apollo Hospital", "Hyderabad", 4.8, "20 mins"),
                new Doctor("Dr. Anjali", "Dermatologist", "Apollo Hospital", "Hyderabad", 4.5, "15 mins"),
                new Doctor("Dr. Kiran", "Orthopedic", "Yashoda Hospital", "Hyderabad", 4.6, "30 mins"),
                new Doctor("Dr. Suresh", "Neurologist", "Manipal Hospital", "Vijayawada", 4.7, "25 mins")));
    }
}
