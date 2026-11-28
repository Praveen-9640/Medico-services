package com.hospital.pharmacy.service;

import com.hospital.common.exception.BadRequestException;
import com.hospital.common.exception.ConflictException;
import com.hospital.common.exception.ResourceNotFoundException;
import com.hospital.pharmacy.dto.MedicineRequest;
import com.hospital.pharmacy.model.Medicine;
import com.hospital.pharmacy.repository.MedicineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MedicineService {

    private final MedicineRepository repository;

    public MedicineService(MedicineRepository repository) {
        this.repository = repository;
    }

    public List<Medicine> findAll() {
        return repository.findAll();
    }

    public List<Medicine> findLowStock(int threshold) {
        return repository.findByQuantityLessThanEqualOrderByQuantityAsc(threshold);
    }

    public Medicine findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Medicine with id " + id + " not found"));
    }

    public Medicine create(MedicineRequest r) {
        if (repository.existsByNameIgnoreCase(r.name().trim())) {
            throw new ConflictException("Medicine '" + r.name() + "' already exists");
        }
        return repository.save(new Medicine(r.name().trim(), r.quantity(), r.price()));
    }

    public Medicine update(Long id, MedicineRequest r) {
        Medicine m = findById(id);
        m.setName(r.name().trim());
        m.setQuantity(r.quantity());
        m.setPrice(r.price());
        return repository.save(m);
    }

    /** Reduces stock; refuses to go below zero. */
    @Transactional
    public Medicine dispense(Long id, int quantity) {
        Medicine m = findById(id);
        if (quantity > m.getQuantity()) {
            throw new BadRequestException("Insufficient stock for '" + m.getName()
                    + "': requested " + quantity + ", available " + m.getQuantity());
        }
        m.setQuantity(m.getQuantity() - quantity);
        return repository.save(m);
    }

    @Transactional
    public Medicine restock(Long id, int quantity) {
        Medicine m = findById(id);
        m.setQuantity(m.getQuantity() + quantity);
        return repository.save(m);
    }

    public void delete(Long id) {
        repository.delete(findById(id));
    }
}
