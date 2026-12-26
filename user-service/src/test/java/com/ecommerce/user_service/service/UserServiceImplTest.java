package com.ecommerce.user_service.service;

import com.ecommerce.user_service.dto.AuthResponse;
import com.ecommerce.user_service.dto.LoginRequest;
import com.ecommerce.user_service.dto.RegisterRequest;
import com.ecommerce.user_service.dto.UserResponse;
import com.ecommerce.user_service.exception.EmailAlreadyExistsException;
import com.ecommerce.user_service.exception.InvalidCredentialsException;
import com.ecommerce.user_service.exception.UserNotFoundException;
import com.ecommerce.user_service.mapper.UserMapper;
import com.ecommerce.user_service.model.Role;
import com.ecommerce.user_service.model.User;
import com.ecommerce.user_service.repository.UserRepository;
import com.ecommerce.user_service.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link UserServiceImpl}. Dependencies are mocked, so no Spring
 * context loads — these run in milliseconds and validate pure business logic.
 *
 * <p>Coverage focuses on:
 * <ul>
 *   <li>Happy paths for register, login, getById</li>
 *   <li>Security-relevant failure modes: duplicate email, wrong password, unknown user</li>
 *   <li>Race-condition handling on register (unique-constraint violation → same 409)</li>
 *   <li>Timing-attack mitigation: BCrypt compare still runs when email is unknown</li>
 * </ul>
 */
@ExtendWith(MockitoExtension.class)
public class UserServiceImplTest {

    @Mock private UserRepository userRepository;
    @Mock private UserMapper userMapper;
    @Mock private JwtService jwtService;
    @Mock private PasswordEncoder passwordEncoder;

    private UserServiceImpl service;

    @BeforeEach
    void setUp() {
        // Note: the service constructor calls passwordEncoder.encode(...) once to build
        // its timing-attack dummyHash. We don't stub it here — the mock returns null,
        // which is fine (dummyHash = null). Individual tests stub what they need.
        service = new UserServiceImpl(userRepository, userMapper, jwtService, passwordEncoder);
    }

    // ─────────────────────────── register ───────────────────────────

    @Test
    @DisplayName("register: duplicate email → EmailAlreadyExistsException, no JWT issued")
    void register_whenEmailExists_throwsConflict() {
        RegisterRequest req = sampleRegister();
        when(userRepository.existsByEmail("jane@example.com")).thenReturn(true);

        assertThatThrownBy(() -> service.register(req))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessageContaining("jane@example.com");

        verify(userRepository, never()).saveAndFlush(any());
        verifyNoInteractions(jwtService);
    }

    @Test
    @DisplayName("register: happy path → hashes password, saves, returns JWT")
    void register_whenValid_hashesAndReturnsToken() {
        RegisterRequest req = sampleRegister();
        User candidate = persistedUser();
        UserResponse userResponse = sampleUserResponse();

        when(userRepository.existsByEmail("jane@example.com")).thenReturn(false);
        when(passwordEncoder.encode("S3cure!Pass")).thenReturn("hashed-pass");
        when(userMapper.toEntity(req, "hashed-pass", Role.CUSTOMER)).thenReturn(candidate);
        when(userRepository.saveAndFlush(candidate)).thenReturn(candidate);
        when(jwtService.generateToken(candidate)).thenReturn("jwt-token");
        when(jwtService.getExpirationSeconds()).thenReturn(900L);
        when(userMapper.toResponse(candidate)).thenReturn(userResponse);

        AuthResponse response = service.register(req);

        assertThat(response.getAccessToken()).isEqualTo("jwt-token");
        assertThat(response.getTokenType()).isEqualTo("Bearer");
        assertThat(response.getExpiresIn()).isEqualTo(900L);
        assertThat(response.getUser()).isEqualTo(userResponse);

        // Proves the layering: raw password → BCrypt in service → encoded passed to mapper.
        verify(passwordEncoder).encode("S3cure!Pass");
        verify(userMapper).toEntity(req, "hashed-pass", Role.CUSTOMER);
    }

    @Test
    @DisplayName("register: DB race (unique-constraint violation) → same conflict as sequential duplicate")
    void register_whenSaveRaces_throwsConflict() {
        RegisterRequest req = sampleRegister();
        User candidate = persistedUser();

        when(userRepository.existsByEmail("jane@example.com")).thenReturn(false);
        when(passwordEncoder.encode("S3cure!Pass")).thenReturn("hashed-pass");
        when(userMapper.toEntity(req, "hashed-pass", Role.CUSTOMER)).thenReturn(candidate);
        when(userRepository.saveAndFlush(candidate))
                .thenThrow(new DataIntegrityViolationException("unique violation"));

        assertThatThrownBy(() -> service.register(req))
                .isInstanceOf(EmailAlreadyExistsException.class)
                .hasMessageContaining("jane@example.com");

        verifyNoInteractions(jwtService);
    }

    // ─────────────────────────── login ───────────────────────────

    @Test
    @DisplayName("login: unknown email → InvalidCredentialsException (no enumeration)")
    void login_whenEmailNotFound_throwsInvalidCredentials() {
        LoginRequest req = sampleLogin("jane@example.com", "S3cure!Pass");
        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.login(req))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid credentials");

        // Timing-attack mitigation: BCrypt compare still ran against the dummy hash.
        verify(passwordEncoder).matches(eq("S3cure!Pass"), any());
    }

    @Test
    @DisplayName("login: wrong password → InvalidCredentialsException (same message as unknown email)")
    void login_whenPasswordWrong_throwsInvalidCredentials() {
        LoginRequest req = sampleLogin("jane@example.com", "WrongPass1!");
        User user = persistedUser();

        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("WrongPass1!", "hashed-pass")).thenReturn(false);

        assertThatThrownBy(() -> service.login(req))
                .isInstanceOf(InvalidCredentialsException.class)
                .hasMessage("Invalid credentials");
    }

    @Test
    @DisplayName("login: happy path → returns a fresh JWT")
    void login_whenValid_returnsToken() {
        LoginRequest req = sampleLogin("jane@example.com", "S3cure!Pass");
        User user = persistedUser();
        UserResponse userResponse = sampleUserResponse();

        when(userRepository.findByEmail("jane@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("S3cure!Pass", "hashed-pass")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("fresh-token");
        when(jwtService.getExpirationSeconds()).thenReturn(900L);
        when(userMapper.toResponse(user)).thenReturn(userResponse);

        AuthResponse response = service.login(req);

        assertThat(response.getAccessToken()).isEqualTo("fresh-token");
        assertThat(response.getUser().getEmail()).isEqualTo("jane@example.com");
    }

    // ─────────────────────────── getById ───────────────────────────

    @Test
    @DisplayName("getById: unknown id → UserNotFoundException")
    void getById_whenNotFound_throws() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getById(99L))
                .isInstanceOf(UserNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    @DisplayName("getById: found → returns mapped response")
    void getById_whenFound_returnsResponse() {
        User user = persistedUser();
        UserResponse expected = sampleUserResponse();

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));
        when(userMapper.toResponse(user)).thenReturn(expected);

        assertThat(service.getById(1L)).isEqualTo(expected);
    }

    // ─────────────────────────── test fixtures ───────────────────────────

    private RegisterRequest sampleRegister() {
        return RegisterRequest.builder()
                .firstName("Jane")
                .lastName("Doe")
                .email("jane@example.com")
                .password("S3cure!Pass")
                .build();
    }

    private LoginRequest sampleLogin(String email, String password) {
        return LoginRequest.builder()
                .email(email)
                .password(password)
                .build();
    }

    private User persistedUser() {
        return User.builder()
                .id(1L)
                .firstName("Jane")
                .lastName("Doe")
                .email("jane@example.com")
                .password("hashed-pass")
                .role(Role.CUSTOMER)
                .enabled(true)
                .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                .build();
    }

    private UserResponse sampleUserResponse() {
        return UserResponse.builder()
                .id(1L)
                .firstName("Jane")
                .lastName("Doe")
                .email("jane@example.com")
                .role(Role.CUSTOMER)
                .enabled(true)
                .createdAt(Instant.parse("2026-01-01T00:00:00Z"))
                .build();
    }
}
