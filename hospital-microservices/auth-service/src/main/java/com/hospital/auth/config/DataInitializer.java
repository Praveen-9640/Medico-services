package com.hospital.auth.config;

import com.hospital.auth.model.Role;
import com.hospital.auth.model.User;
import com.hospital.auth.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Seeds one demo account per role (only the ones that do not exist yet). */
@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final boolean seed;

    public DataInitializer(UserRepository userRepository, PasswordEncoder passwordEncoder,
                           @Value("${app.seed-demo-users:true}") boolean seed) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.seed = seed;
    }

    @Override
    public void run(String... args) {
        if (!seed) {
            return;
        }
        create("System Admin", "admin@vhms.com", "Admin@123", Role.ADMIN);
        create("Dr. Sharma", "doctor@vhms.com", "Doctor@123", Role.DOCTOR);
        create("Ravi Kumar", "patient@vhms.com", "Patient@123", Role.PATIENT);
        create("Pharma One", "pharmacist@vhms.com", "Pharma@123", Role.PHARMACIST);
    }

    private void create(String name, String email, String rawPassword, Role role) {
        if (!userRepository.existsByEmail(email)) {
            userRepository.save(new User(name, email, passwordEncoder.encode(rawPassword), role));
        }
    }
}
