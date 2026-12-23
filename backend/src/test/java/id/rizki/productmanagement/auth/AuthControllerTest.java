package id.rizki.productmanagement.auth;

import id.rizki.productmanagement.auth.controller.AuthController;
import id.rizki.productmanagement.auth.dto.LoginRequest;
import id.rizki.productmanagement.auth.dto.LoginResponse;
import id.rizki.productmanagement.auth.dto.RegisterRequest;
import id.rizki.productmanagement.auth.dto.UserResponse;
import id.rizki.productmanagement.auth.service.AuthService;
import id.rizki.productmanagement.common.ApiException;
import id.rizki.productmanagement.common.GlobalExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;
    private MockMvc mockMvc;
    private static final String VALID_REQUEST = """
            {"email":"user@example.com","password":"password123"}
            """;

    @BeforeEach
    void setUp() {
        // Test HTTP behavior without starting a server or using a database.
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authService))
                .setControllerAdvice(new GlobalExceptionHandler()).build();
    }

    @Test
    void registerReturnsCreatedUser() throws Exception {
        when(authService.register(any())).thenReturn(new UserResponse(1, "user@example.com"));
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.email").value("user@example.com"))
                .andExpect(jsonPath("$.password").doesNotExist());
        verify(authService).register(new RegisterRequest("user@example.com", "password123"));
    }

    @Test
    void loginReturnsToken() throws Exception {
        when(authService.login(any())).thenReturn(new LoginResponse("test-token", "Bearer", 1800,
                new UserResponse(1, "user@example.com")));
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").value("test-token"))
                .andExpect(jsonPath("$.expiresIn").value(1800));
        verify(authService).login(new LoginRequest("user@example.com", "password123"));
    }

    @Test
    void registerRejectsInvalidInputBeforeCallingService() throws Exception {
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"invalid","password":"short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.email").exists())
                .andExpect(jsonPath("$.errors.password").exists());
        verifyNoInteractions(authService);
    }

    @Test
    void loginRejectsBlankPassword() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"user@example.com","password":""}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password").exists());
        verifyNoInteractions(authService);
    }

    @Test
    void registerReturnsConflictForExistingEmail() throws Exception {
        when(authService.register(any())).thenThrow(new ApiException(HttpStatus.CONFLICT, "Email is already registered."));
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Email is already registered."));
    }

    @Test
    void loginReturnsUnauthorizedForWrongCredentials() throws Exception {
        when(authService.login(any())).thenThrow(new ApiException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect."));
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(VALID_REQUEST))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void malformedJsonReturnsBadRequest() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
        verifyNoInteractions(authService);
    }
}
