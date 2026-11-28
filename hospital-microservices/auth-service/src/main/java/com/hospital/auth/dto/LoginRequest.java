package com.hospital.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/** "role" is optional: when the UI sends the selected portal, it must match the account's role. */
public record LoginRequest(
        @NotBlank(message = "Email is required") @Email(message = "Email format is invalid") String email,
        @NotBlank(message = "Password is required") String password,
        String role) {
}
