package com.hospital.pharmacy.controller;

import com.hospital.pharmacy.dto.DispenseRequest;
import com.hospital.pharmacy.dto.MedicineRequest;
import com.hospital.pharmacy.model.Medicine;
import com.hospital.pharmacy.service.MedicineService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/medicines")
public class MedicineController {

    private final MedicineService service;

    public MedicineController(MedicineService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','DOCTOR','PHARMACIST')")
    public List<Medicine> list() {
        return service.findAll();
    }

    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    public List<Medicine> lowStock(@RequestParam(defaultValue = "10") int threshold) {
        return service.findLowStock(threshold);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','DOCTOR','PHARMACIST')")
    public Medicine get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    @ResponseStatus(HttpStatus.CREATED)
    public Medicine create(@Valid @RequestBody MedicineRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    public Medicine update(@PathVariable Long id, @Valid @RequestBody MedicineRequest request) {
        return service.update(id, request);
    }

    @PostMapping("/{id}/dispense")
    @PreAuthorize("hasRole('PHARMACIST')")
    public Medicine dispense(@PathVariable Long id, @Valid @RequestBody DispenseRequest request) {
        return service.dispense(id, request.quantity());
    }

    @PostMapping("/{id}/restock")
    @PreAuthorize("hasAnyRole('ADMIN','PHARMACIST')")
    public Medicine restock(@PathVariable Long id, @Valid @RequestBody DispenseRequest request) {
        return service.restock(id, request.quantity());
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
