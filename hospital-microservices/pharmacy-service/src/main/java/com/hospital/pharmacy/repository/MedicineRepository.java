package com.hospital.pharmacy.repository;

import com.hospital.pharmacy.model.Medicine;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MedicineRepository extends JpaRepository<Medicine, Long> {
    boolean existsByNameIgnoreCase(String name);
    List<Medicine> findByQuantityLessThanEqualOrderByQuantityAsc(int quantity);
}
