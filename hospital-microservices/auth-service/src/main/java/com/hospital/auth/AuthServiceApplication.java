package com.hospital.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** "com.hospital.common" is scanned to pick up the shared JWT security + error handling. */
@SpringBootApplication(scanBasePackages = {"com.hospital.auth", "com.hospital.common"})
public class AuthServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
