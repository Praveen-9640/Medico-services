package com.hospital.pharmacy.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

public record MedicineRequest(
        @NotBlank(message = "Medicine name is required") String name,
        @Min(value = 0, message = "Quantity cannot be negative") int quantity,
        @DecimalMin(value = "0.0", message = "Price cannot be negative") BigDecimal price) {
}
