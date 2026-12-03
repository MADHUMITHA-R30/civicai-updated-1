package com.civicai.controller;

import com.civicai.dto.AuthDTOs.*;
import com.civicai.config.UserDetailsImpl;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.civicai.service.AuthService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;


@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private AuthService authService;

    private static final long WINDOW_MILLIS = 15 * 60 * 1000L;
    private static final int MAX_ATTEMPTS = 12;
    private final ConcurrentMap<String, AttemptWindow> attempts = new ConcurrentHashMap<>();

    private void enforceRateLimit(HttpServletRequest request, String action) {
        String forwardedFor = request.getHeader("X-Forwarded-For");
        String clientAddress = forwardedFor == null || forwardedFor.isBlank()
                ? request.getRemoteAddr() : forwardedFor.split(",")[0].trim();
        String key = action + ":" + clientAddress;
        long now = Instant.now().toEpochMilli();
        AttemptWindow window = attempts.compute(key, (ignored, current) -> {
            if (current == null || now - current.startedAt >= WINDOW_MILLIS) return new AttemptWindow(now, 1);
            current.count++;
            return current;
        });
        if (window.count > MAX_ATTEMPTS) {
            throw new ResponseStatusException(HttpStatus.TOO_MANY_REQUESTS, "Too many attempts. Please wait 15 minutes and try again.");
        }
    }

    private static class AttemptWindow {
        private final long startedAt;
        private int count;
        private AttemptWindow(long startedAt, int count) { this.startedAt = startedAt; this.count = count; }
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        enforceRateLimit(servletRequest, "admin-login");
        return ResponseEntity.ok(authService.login(request));
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest request, HttpServletRequest servletRequest) {
        enforceRateLimit(servletRequest, "citizen-register");
        return ResponseEntity.ok(authService.citizenRegister(request));
    }

    @PostMapping("/change-password")
    @PreAuthorize("hasAnyRole('DEPARTMENT_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<java.util.Map<String, String>> changePassword(
            @AuthenticationPrincipal UserDetailsImpl principal,
            @RequestBody ChangePasswordRequest request) {
        authService.changeAdminPassword(principal.getUser().getId(), request.getCurrentPassword(), request.getNewPassword());
        return ResponseEntity.ok(java.util.Map.of("message", "Password updated successfully."));
    }

    public static class ChangePasswordRequest {
        private String currentPassword;
        private String newPassword;
        public String getCurrentPassword() { return currentPassword; }
        public void setCurrentPassword(String currentPassword) { this.currentPassword = currentPassword; }
        public String getNewPassword() { return newPassword; }
        public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    }

    @PostMapping("/citizen/register")
    public ResponseEntity<AuthResponse> citizenRegister(@RequestBody RegisterRequest request, HttpServletRequest servletRequest) {
        enforceRateLimit(servletRequest, "citizen-register");
        return ResponseEntity.ok(authService.citizenRegister(request));
    }

    @PostMapping("/citizen/login")
    public ResponseEntity<AuthResponse> citizenLogin(@RequestBody LoginRequest request, HttpServletRequest servletRequest) {
        enforceRateLimit(servletRequest, "citizen-login");
        return ResponseEntity.ok(authService.citizenLogin(request));
    }
}
