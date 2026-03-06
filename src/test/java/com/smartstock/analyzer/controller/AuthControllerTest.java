package com.smartstock.analyzer.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartstock.analyzer.config.TestSecurityConfig;
import com.smartstock.analyzer.dto.AuthResponse;
import com.smartstock.analyzer.dto.LoginRequest;
import com.smartstock.analyzer.dto.RegisterRequest;
import com.smartstock.analyzer.security.JwtAuthenticationFilter;
import com.smartstock.analyzer.security.JwtTokenProvider;
import com.smartstock.analyzer.service.AuthService;
import com.smartstock.analyzer.service.CustomUserDetailsService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(controllers = AuthController.class, excludeAutoConfiguration = {
        org.springframework.boot.autoconfigure.cache.CacheAutoConfiguration.class,
        org.springframework.boot.autoconfigure.data.redis.RedisAutoConfiguration.class,
        org.springframework.boot.autoconfigure.data.redis.RedisRepositoriesAutoConfiguration.class
})
@Import(TestSecurityConfig.class)
class AuthControllerTest {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;

    @MockBean
    AuthService authService;
    @MockBean
    com.smartstock.analyzer.security.JwtTokenProvider jwtTokenProvider;
    @MockBean
    com.smartstock.analyzer.service.CustomUserDetailsService customUserDetailsService;

    private AuthResponse sampleToken() {
        return AuthResponse.of("test.jwt.token", 86400000L, "john", "john@example.com", "ROLE_USER");
    }

    @Test
    @DisplayName("POST /api/auth/register — valid request returns 201 with ApiResponse")
    void register_validRequest_returns201() throws Exception {
        RegisterRequest req = new RegisterRequest("john", "john@example.com", "password123");
        when(authService.register(any(RegisterRequest.class))).thenReturn(sampleToken());

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.token").value("test.jwt.token"))
                .andExpect(jsonPath("$.data.username").value("john"))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"));
    }

    @Test
    @DisplayName("POST /api/auth/register — blank username returns 400 with validation error")
    void register_blankUsername_returns400() throws Exception {
        RegisterRequest req = new RegisterRequest("", "john@example.com", "password123");

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("POST /api/auth/register — invalid email returns 400")
    void register_invalidEmail_returns400() throws Exception {
        RegisterRequest req = new RegisterRequest("john", "not-an-email", "password123");

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("POST /api/auth/register — password < 8 chars returns 400")
    void register_shortPassword_returns400() throws Exception {
        RegisterRequest req = new RegisterRequest("john", "john@example.com", "abc");

        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /api/auth/login — valid credentials returns 200 with token")
    void login_validCredentials_returns200() throws Exception {
        LoginRequest req = new LoginRequest("john", "password123");
        when(authService.login(any(LoginRequest.class))).thenReturn(sampleToken());

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.message").value("Login successful"));
    }

    @Test
    @DisplayName("POST /api/auth/login — blank password returns 400")
    void login_blankPassword_returns400() throws Exception {
        LoginRequest req = new LoginRequest("john", "");

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    @DisplayName("POST /api/auth/login — service throws RuntimeException returns 400")
    void login_badCredentials_returns400() throws Exception {
        LoginRequest req = new LoginRequest("john", "wrongpassword");
        when(authService.login(any(LoginRequest.class)))
                .thenThrow(new RuntimeException("User not found: john"));

        mockMvc.perform(post("/api/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("User not found: john"));
    }
}
