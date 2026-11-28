package com.hospital.pharmacy.config;

import com.hospital.pharmacy.model.Medicine;
import com.hospital.pharmacy.repository.MedicineRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;

@Component
public class DataInitializer implements CommandLineRunner {

    private final MedicineRepository repository;

    public DataInitializer(MedicineRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) {
        if (repository.count() > 0) {
            return;
        }
        repository.saveAll(List.of(
                new Medicine("Paracetamol 500mg", 200, new BigDecimal("2.50")),
                new Medicine("Amoxicillin 250mg", 80, new BigDecimal("8.00")),
                new Medicine("Cetirizine 10mg", 5, new BigDecimal("3.00")),
                new Medicine("Ibuprofen 400mg", 8, new BigDecimal("4.20")),
                new Medicine("Metformin 500mg", 120, new BigDecimal("5.10"))));
    }
}
