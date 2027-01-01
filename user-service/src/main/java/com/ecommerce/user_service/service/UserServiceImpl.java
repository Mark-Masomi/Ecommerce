package com.ecommerce.user_service.service;

import com.ecommerce.user_service.dto.AuthResponse;
import com.ecommerce.user_service.dto.LoginRequest;
import com.ecommerce.user_service.dto.RegisterRequest;
import com.ecommerce.user_service.dto.UserResponse;
import com.ecommerce.user_service.exception.AccountLockedException;
import com.ecommerce.user_service.exception.EmailAlreadyExistsException;
import com.ecommerce.user_service.exception.InvalidCredentialsException;
import com.ecommerce.user_service.exception.UserNotFoundException;
import com.ecommerce.user_service.mapper.UserMapper;
import com.ecommerce.user_service.model.Role;
import com.ecommerce.user_service.model.User;
import com.ecommerce.user_service.repository.UserRepository;
import com.ecommerce.user_service.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class UserServiceImpl implements UserService {
    private final String dummyHash;
    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final int maxFailedAttempts;
    private final Duration lockoutDuration;

    public UserServiceImpl(UserRepository userRepository,
                           UserMapper userMapper,
                           JwtService jwtService,
                           PasswordEncoder passwordEncoder,
                           @Value("${security.lockout.max-attempts:5}") int maxFailedAttempts,
                           @Value("${security.lockout.lock-minutes:15}") long lockoutMinutes) {
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.maxFailedAttempts = maxFailedAttempts;
        this.lockoutDuration = Duration.ofMinutes(lockoutMinutes);
        this.dummyHash = passwordEncoder.encode("timing-attack-mitigation-placeholder");
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new EmailAlreadyExistsException(request.getEmail());
        }
        String encodedPassword = passwordEncoder.encode(request.getPassword());
        User user = userMapper.toEntity(request, encodedPassword, Role.CUSTOMER);
        try {
            User saved = userRepository.saveAndFlush(user);
            return buildAuthResponse(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new EmailAlreadyExistsException(request.getEmail());
        }
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        Optional<User> maybeUser = userRepository.findByEmail(request.getEmail());

        if (maybeUser.isPresent()) {
            User u = maybeUser.get();
            if (u.getLockedUntil() != null) {
                if (u.getLockedUntil().isAfter(Instant.now())) {
                    throw new AccountLockedException(u.getLockedUntil());
                }
                // Lock expired — clear it before evaluating the password.
                u.setLockedUntil(null);
                u.setFailedLoginAttempts(0);
                userRepository.save(u);
            }
        }

        String storedHash = maybeUser.map(User::getPassword).orElse(dummyHash);
        boolean passwordMatches = passwordEncoder.matches(request.getPassword(), storedHash);

        if (maybeUser.isEmpty() || !passwordMatches) {
            if (maybeUser.isPresent()) {
                User u = maybeUser.get();
                int attempts = u.getFailedLoginAttempts() + 1;
                u.setFailedLoginAttempts(attempts);
                if (attempts >= maxFailedAttempts) {
                    u.setLockedUntil(Instant.now().plus(lockoutDuration));
                }
                userRepository.save(u);
                if (u.getLockedUntil() != null && u.getLockedUntil().isAfter(Instant.now())) {
                    throw new AccountLockedException(u.getLockedUntil());
                }
            }
            throw new InvalidCredentialsException();
        }

        User user = maybeUser.get();
        if (user.getFailedLoginAttempts() > 0 || user.getLockedUntil() != null) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
            userRepository.save(user);
        }
        return buildAuthResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
        return userMapper.toResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        String token = jwtService.generateToken(user);
        return AuthResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresIn(jwtService.getExpirationSeconds())
                .user(userMapper.toResponse(user))
                .build();
    }


}
