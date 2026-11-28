package com.hospital.auth.service;

import com.hospital.auth.dto.*;
import com.hospital.auth.model.Role;
import com.hospital.auth.model.User;
import com.hospital.auth.repository.UserRepository;
import com.hospital.common.exception.BadRequestException;
import com.hospital.common.exception.ConflictException;
import com.hospital.common.exception.ForbiddenException;
import com.hospital.common.exception.ResourceNotFoundException;
import com.hospital.common.exception.UnauthorizedException;
import com.hospital.common.security.JwtUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final Map<String, Integer> failedAttempts = new ConcurrentHashMap<>();

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public UserResponse signup(SignupRequest request) {
        Role role = parseRole(request.role());
        if (role == Role.ADMIN) {
            throw new BadRequestException("Admin accounts cannot be self-registered");
        }
        String email = normalize(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        User user = new User(request.name().trim(), email, passwordEncoder.encode(request.password()), role);
        return UserResponse.from(userRepository.save(user));
    }

    public AuthResponse login(LoginRequest request) {
        // same message for "unknown email" and "wrong password" -> no user enumeration
        String email = normalize(request.email());
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));

        if (!passwordEncoder.matches(request.password(), user.getPassword())) {
            int attempts = failedAttempts.merge(email, 1, Integer::sum);
            if (attempts >= 3) {
                userRepository.delete(user);
                failedAttempts.remove(email);
                throw new UnauthorizedException("Your email account has been removed due to 3 consecutive incorrect password attempts.");
            }
            throw new UnauthorizedException("Invalid email or password");
        }

        failedAttempts.remove(email);

        if (request.role() != null && !request.role().isBlank()
                && parseRole(request.role()) != user.getRole()) {
            throw new ForbiddenException("This account is not registered as " + request.role().toUpperCase(Locale.ROOT));
        }

        String token = jwtUtil.generateToken(user.getId(), user.getName(), user.getEmail(), user.getRole().name());
        return new AuthResponse(token, "Bearer", jwtUtil.getExpirationMs(), UserResponse.from(user));
    }

    public UserResponse getByEmail(String email) {
        return userRepository.findByEmail(email)
                .map(UserResponse::from)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    public List<UserResponse> getAllUsers() {
        return userRepository.findAll().stream().map(UserResponse::from).toList();
    }

    public void deleteUser(Long id, String requesterEmail) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User with id " + id + " not found"));
        if (user.getEmail().equalsIgnoreCase(requesterEmail)) {
            throw new BadRequestException("You cannot delete your own account");
        }
        userRepository.delete(user);
    }

    private Role parseRole(String role) {
        try {
            return Role.valueOf(role.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new BadRequestException("Invalid role '" + role + "'. Allowed: ADMIN, DOCTOR, PATIENT, PHARMACIST");
        }
    }

    private String normalize(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
