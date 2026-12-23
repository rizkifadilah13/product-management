package id.rizki.productmanagement.auth.service;

import id.rizki.productmanagement.auth.dto.LoginRequest;
import id.rizki.productmanagement.auth.dto.LoginResponse;
import id.rizki.productmanagement.auth.dto.RegisterRequest;
import id.rizki.productmanagement.auth.dto.UserResponse;
import id.rizki.productmanagement.auth.entity.AppUser;
import id.rizki.productmanagement.auth.repository.UserRepository;
import id.rizki.productmanagement.common.ApiException;
import id.rizki.productmanagement.security.JwtService;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Logger log = LogManager.getLogger(AuthService.class);
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        checkPasswordSize(request.password());
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered.");
        }

        AppUser user = new AppUser(email, passwordEncoder.encode(request.password()));
        try {
            // The unique constraint also protects two registrations at the same time.
            user = userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered.");
        }
        log.info("User registered. userId={}", user.getId());
        return UserResponse.from(user);
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        checkPasswordSize(request.password());
        AppUser user = userRepository.findByEmail(normalizeEmail(request.email())).orElse(null);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.warn("Login failed. Email or password is incorrect.");
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect.");
        }

        log.info("User logged in. userId={}", user.getId());
        return new LoginResponse(jwtService.createToken(user.getId()), "Bearer",
                JwtService.TOKEN_LIFETIME_SECONDS, UserResponse.from(user));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void checkPasswordSize(String password) {
        // BCrypt accepts at most 72 bytes, including passwords with non-English characters.
        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must use 72 UTF-8 bytes or fewer.");
        }
    }
}
