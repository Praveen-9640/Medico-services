package com.hospital.patient.client;

import com.hospital.patient.dto.DoctorDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

/**
 * Service-to-service call. "doctor-service" is resolved through Eureka and
 * load balanced - no hard-coded host or port anywhere.
 */
@FeignClient(name = "doctor-service")
public interface DoctorClient {

    @GetMapping("/api/doctors/lookup")
    DoctorDto lookup(@RequestParam("name") String name, @RequestParam("hospital") String hospital);
}
