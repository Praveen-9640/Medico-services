package com.hospital.pharmacy.dto;

import jakarta.validation.constraints.Min;

public record DispenseRequest(@Min(value = 1, message = "Quantity must be at least 1") int quantity) {
}
