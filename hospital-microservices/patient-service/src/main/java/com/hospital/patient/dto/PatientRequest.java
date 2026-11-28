package com.hospital.patient.dto;

import jakarta.validation.constraints.*;

/** Same JSON fields that the React booking form already sends. */
public record PatientRequest(
        @NotBlank(message = "Name is required") String name,
        @Min(value = 0, message = "Age must be between 0 and 120")
        @Max(value = 120, message = "Age must be between 0 and 120") int age,
        @NotBlank(message = "Gender is required") String gender,
        @NotBlank(message = "Blood group is required") String bloodGroup,
        @NotBlank(message = "Phone is required")
        @Pattern(regexp = "^[0-9+\\- ]{7,15}$", message = "Phone number is invalid") String phone,
        @Email(message = "Email format is invalid") String email,
        @NotBlank(message = "Location is required") String location,
        @NotBlank(message = "Hospital is required") String hospital,
        @NotBlank(message = "Doctor is required") String doctor,
        @NotBlank(message = "Date is required") String date,
        @NotBlank(message = "Time is required") String time,
        String insurance,
        @NotBlank(message = "Symptoms are required") String symptoms,
        boolean emergency) {
}
