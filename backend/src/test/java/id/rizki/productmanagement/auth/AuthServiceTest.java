package id.rizki.productmanagement.auth;

import id.rizki.productmanagement.auth.dto.LoginRequest;
import id.rizki.productmanagement.auth.dto.RegisterRequest;
import id.rizki.productmanagement.auth.entity.AppUser;
import id.rizki.productmanagement.auth.repository.UserRepository;
import id.rizki.productmanagement.auth.service.AuthService;
import id.rizki.productmanagement.common.ApiException;
import id.rizki.productmanagement.security.JwtService;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private JwtService jwtService;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepository, passwordEncoder, jwtService);
    }

    @Test
    void registerNormalizesEmailAndHashesPassword() {
        when(userRepository.saveAndFlush(any())).thenAnswer(invocation -> {
            AppUser user = invocation.getArgument(0);
            assertNotEquals("password123", user.getPasswordHash());
            assertTrue(passwordEncoder.matches("password123", user.getPasswordHash()));
            return user;
        });
        var response = authService.register(new RegisterRequest("USER@EXAMPLE.COM", "password123"));
        assertEquals("user@example.com", response.email());
        verify(userRepository).existsByEmail("user@example.com");
    }

    @Test
    void duplicateEmailReturnsConflict() {
        when(userRepository.existsByEmail("user@example.com")).thenReturn(true);
        ApiException exception = assertThrows(ApiException.class,
                () -> authService.register(new RegisterRequest("user@example.com", "password123")));
        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
    }

    @Test
    void databaseDuplicateAlsoReturnsConflict() {
        when(userRepository.saveAndFlush(any())).thenThrow(new DataIntegrityViolationException("duplicate email"));
        ApiException exception = assertThrows(ApiException.class,
                () -> authService.register(new RegisterRequest("user@example.com", "password123")));
        assertEquals(HttpStatus.CONFLICT, exception.getStatus());
    }

    @Test
    void loginReturnsTokenForCorrectPassword() {
        AppUser user = new AppUser("user@example.com", passwordEncoder.encode("password123"));
        ReflectionTestUtils.setField(user, "id", 1);
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(jwtService.createToken(1)).thenReturn("test-token");
        var response = authService.login(new LoginRequest("USER@EXAMPLE.COM", "password123"));
        assertEquals("test-token", response.accessToken());
        assertEquals("Bearer", response.tokenType());
        assertEquals(1800, response.expiresIn());
    }

    @Test
    void unknownEmailAndWrongPasswordUseSameError() {
        when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());
        AppUser user = new AppUser("user@example.com", passwordEncoder.encode("password123"));
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        ApiException unknown = assertThrows(ApiException.class,
                () -> authService.login(new LoginRequest("unknown@example.com", "password123")));
        ApiException wrong = assertThrows(ApiException.class,
                () -> authService.login(new LoginRequest("user@example.com", "wrong-password")));
        assertEquals(HttpStatus.UNAUTHORIZED, unknown.getStatus());
        assertEquals(unknown.getMessage(), wrong.getMessage());
    }

    @Test
    void passwordOverBcryptByteLimitReturnsBadRequest() {
        String password = "あ".repeat(30);
        ApiException exception = assertThrows(ApiException.class,
                () -> authService.register(new RegisterRequest("user@example.com", password)));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
        assertThrows(ApiException.class, () -> authService.login(new LoginRequest("user@example.com", password)));
        verifyNoInteractions(userRepository);
    }
}
