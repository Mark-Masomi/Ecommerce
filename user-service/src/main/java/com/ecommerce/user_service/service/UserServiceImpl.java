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
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Business logic for registration, login, and user lookups.
 * Controllers call this; it never talks HTTP.
 */
@Service
public class UserServiceImpl implements UserService {
    /**
     * Pre-computed BCrypt hash of a value that is never a real password.
     * Used to equalize timing between "email not found" and "wrong password"
     * so attackers cannot enumerate accounts by measuring response time.
     * The hash is regenerated at startup with the currently-configured encoder.
     */
    private final String dummyHash;

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl (UserRepository userRepository,
                            UserMapper userMapper,
                            JwtService jwtService,
                            PasswordEncoder passwordEncoder){
        this.userRepository = userRepository;
        this.userMapper = userMapper;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.dummyHash = passwordEncoder.encode("timing-attack-mitigation-placeholder");
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByEmail(request.getEmail())){
            throw new EmailAlreadyExistsException(request.getEmail());
        }
        // Hashing happens here in the service — never in the controller or mapper.
        // BCrypt output goes into User.password; the raw password never leaves this method.
        String encodedPassword = passwordEncoder.encode(request.getPassword());

        // Public registration always creates a CUSTOMER.
        // The RegisterRequest DTO has no role field — clients cannot choose their role.
        User user = userMapper.toEntity(request,encodedPassword, Role.CUSTOMER);

        try {
            // saveAndFlush forces the DB write + unique-constraint check right now,
            // not lazily at transaction commit. That way a concurrent-registration
            // race surfaces as a DataIntegrityViolationException we can convert
            // into the same 409 the sequential case returns.
            User saved = userRepository.saveAndFlush(user);


            return buildAuthResponse(saved);
        }catch (DataIntegrityViolationException ex){
            // Lost a race: another request registered the same email between
            // our existsByEmail() check and this insert.
            throw new EmailAlreadyExistsException(request.getEmail());
        }


    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        Optional<User> maybeUser = userRepository.findByEmail(request.getEmail());

        // Always run a BCrypt compare — even when the user does not exist —
        // so both paths take the same ~100ms. Otherwise an attacker could
        // enumerate valid emails by timing "instant fail" vs "slow fail".
        String storedHash = maybeUser.map(User::getPassword).orElse(dummyHash);
        boolean passwordMatches = passwordEncoder.matches(request.getPassword(),storedHash);

        // Single generic exception for both failure cases → no user enumeration.
        if (maybeUser.isEmpty() || !passwordMatches){
            throw new InvalidCredentialsException();
        }
        return buildAuthResponse(maybeUser.get());
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));

        return userMapper.toResponse(user);
    }

    /**
     * Shared response builder for the two auth flows — register and login
     * produce the same shape. Kept private so callers cannot skip token generation.
     */
    private AuthResponse buildAuthResponse(User user){
        String token = jwtService.generateToken(user);
        return AuthResponse.builder()
                .accessToken(token)
                .tokenType("Bearer")
                .expiresIn(jwtService.getExpirationSeconds())
                .user(userMapper.toResponse(user))
                .build();
    }


}
