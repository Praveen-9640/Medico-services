package com.hospital.auth;

import com.hospital.auth.dto.*;
import com.hospital.auth.model.Role;
import com.hospital.auth.model.User;
import com.hospital.auth.repository.UserRepository;
import com.hospital.auth.service.AuthService;
import com.hospital.common.exception.*;
import com.hospital.common.security.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Pure unit tests: repository is mocked, no Spring context. */
@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    private final PasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtUtil jwtUtil = new JwtUtil("unit-test-secret-key-that-is-at-least-32-chars!!", 60_000);
    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, encoder, jwtUtil);
    }

    private User storedUser(Role role) {
        User u = new User("Asha", "asha@vhms.com", encoder.encode("secret1"), role);
        u.setId(5L);
        return u;
    }

    // ---------- signup ----------
    @Test
    void signup_validRequest_savesUserWithHashedPassword() {
        when(userRepository.existsByEmail("asha@vhms.com")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        UserResponse res = authService.signup(new SignupRequest("Asha", "Asha@VHMS.com", "secret1", "patient"));

        assertEquals("asha@vhms.com", res.email());      // normalised
        assertEquals("PATIENT", res.role());
        verify(userRepository).save(argThat(u -> !u.getPassword().equals("secret1")
                && encoder.matches("secret1", u.getPassword())));
    }

    @Test
    void signup_duplicateEmail_throwsConflict() {
        when(userRepository.existsByEmail("asha@vhms.com")).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> authService.signup(new SignupRequest("Asha", "asha@vhms.com", "secret1", "PATIENT")));
        verify(userRepository, never()).save(any());
    }

    @Test
    void signup_adminRole_isRejected() {
        assertThrows(BadRequestException.class,
                () -> authService.signup(new SignupRequest("Eve", "eve@vhms.com", "secret1", "ADMIN")));
    }

    @Test
    void signup_unknownRole_isRejected() {
        assertThrows(BadRequestException.class,
                () -> authService.signup(new SignupRequest("Eve", "eve@vhms.com", "secret1", "NURSE")));
    }

    // ---------- login ----------
    @Test
    void login_validCredentials_returnsJwtWithRole() {
        when(userRepository.findByEmail("asha@vhms.com")).thenReturn(Optional.of(storedUser(Role.DOCTOR)));

        AuthResponse res = authService.login(new LoginRequest("asha@vhms.com", "secret1", "doctor"));

        assertEquals("Bearer", res.tokenType());
        assertTrue(jwtUtil.isValid(res.token()));
        assertEquals("DOCTOR", jwtUtil.parseToken(res.token()).get("role", String.class));
    }

    @Test
    void login_wrongPassword_throwsUnauthorized() {
        when(userRepository.findByEmail("asha@vhms.com")).thenReturn(Optional.of(storedUser(Role.DOCTOR)));

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("asha@vhms.com", "WRONG", null)));
    }

    @Test
    void login_unknownEmail_throwsUnauthorized() {
        when(userRepository.findByEmail("nobody@vhms.com")).thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class,
                () -> authService.login(new LoginRequest("nobody@vhms.com", "secret1", null)));
    }

    @Test
    void login_wrongPortalRole_throwsForbidden() {
        when(userRepository.findByEmail("asha@vhms.com")).thenReturn(Optional.of(storedUser(Role.PATIENT)));

        assertThrows(ForbiddenException.class,
                () -> authService.login(new LoginRequest("asha@vhms.com", "secret1", "ADMIN")));
    }

    // ---------- admin ----------
    @Test
    void deleteUser_ownAccount_isRejected() {
        when(userRepository.findById(5L)).thenReturn(Optional.of(storedUser(Role.ADMIN)));

        assertThrows(BadRequestException.class, () -> authService.deleteUser(5L, "asha@vhms.com"));
        verify(userRepository, never()).delete(any());
    }

    @Test
    void deleteUser_missingUser_throwsNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> authService.deleteUser(99L, "admin@vhms.com"));
    }
}
