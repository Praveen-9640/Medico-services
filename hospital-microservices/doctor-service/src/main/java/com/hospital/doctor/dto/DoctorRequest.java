package com.hospital.doctor.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

public record DoctorRequest(
        @NotBlank(message = "Name is required") String name,
        @NotBlank(message = "Specialization is required") String specialization,
        @NotBlank(message = "Hospital is required") String hospital,
        @NotBlank(message = "Location is required") String location,
        @DecimalMin(value = "0.0", message = "Rating must be between 0 and 5")
        @DecimalMax(value = "5.0", message = "Rating must be between 0 and 5") Double rating,
        String waitTime) {
}
