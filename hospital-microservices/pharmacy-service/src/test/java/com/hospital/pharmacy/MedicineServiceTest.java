package com.hospital.pharmacy;

import com.hospital.common.exception.BadRequestException;
import com.hospital.common.exception.ConflictException;
import com.hospital.common.exception.ResourceNotFoundException;
import com.hospital.pharmacy.dto.MedicineRequest;
import com.hospital.pharmacy.model.Medicine;
import com.hospital.pharmacy.repository.MedicineRepository;
import com.hospital.pharmacy.service.MedicineService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MedicineServiceTest {

    @Mock
    private MedicineRepository repository;
    private MedicineService service;

    @BeforeEach
    void setUp() {
        service = new MedicineService(repository);
    }

    private Medicine stock(int qty) {
        return new Medicine("Aspirin", qty, new BigDecimal("1.00"));
    }

    @Test
    void dispense_reducesStock() {
        Medicine m = stock(10);
        when(repository.findById(1L)).thenReturn(Optional.of(m));
        when(repository.save(m)).thenReturn(m);

        assertEquals(7, service.dispense(1L, 3).getQuantity());
    }

    @Test
    void dispense_moreThanAvailable_isRejectedAndStockUntouched() {
        Medicine m = stock(2);
        when(repository.findById(1L)).thenReturn(Optional.of(m));

        assertThrows(BadRequestException.class, () -> service.dispense(1L, 5));
        assertEquals(2, m.getQuantity());
        verify(repository, never()).save(any());
    }

    @Test
    void dispense_exactlyAllStock_leavesZero() {
        Medicine m = stock(4);
        when(repository.findById(1L)).thenReturn(Optional.of(m));
        when(repository.save(m)).thenReturn(m);

        assertEquals(0, service.dispense(1L, 4).getQuantity());
    }

    @Test
    void restock_addsQuantity() {
        Medicine m = stock(4);
        when(repository.findById(1L)).thenReturn(Optional.of(m));
        when(repository.save(m)).thenReturn(m);

        assertEquals(24, service.restock(1L, 20).getQuantity());
    }

    @Test
    void create_duplicateName_throwsConflict() {
        when(repository.existsByNameIgnoreCase("Aspirin")).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> service.create(new MedicineRequest("Aspirin", 5, BigDecimal.ONE)));
    }

    @Test
    void findById_missing_throwsNotFound() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service.findById(9L));
    }
}
