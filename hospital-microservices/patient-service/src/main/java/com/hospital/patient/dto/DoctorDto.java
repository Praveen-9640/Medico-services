package com.hospital.patient.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** What patient-service needs to know about a doctor (response of doctor-service). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record DoctorDto(Long id, String name, String specialization, String hospital,
                        String location, Double rating, String waitTime) {
}
