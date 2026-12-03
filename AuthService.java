package com.civicai.service;

import com.civicai.config.JwtUtils;
import com.civicai.dto.AuthDTOs.*;
import com.civicai.entity.User;
import com.civicai.enums.Role;
import com.civicai.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private JwtUtils jwtUtils;

    public AuthResponse login(LoginRequest req) {
        User user = userRepository.findByEmailOrMobile(req.getIdentifier(), req.getIdentifier())
                .orElseThrow(() -> new RuntimeException("Invalid credentials or user not found."));

        if (user.getRole() == Role.ROLE_CITIZEN) {
            throw new RuntimeException("Citizens must use the name and mobile number login option.");
        }
        if ("BLOCKED".equalsIgnoreCase(user.getAccountStatus())) {
            throw new RuntimeException("Account has been blocked by system administration.");
        }

        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(req.getIdentifier(), req.getPassword())
        );

        return createAuthResponse(user);
    }

    public void changeAdminPassword(Long userId, String currentPassword, String newPassword) {
        User user = userRepository.findById(userId).orElseThrow(() -> new RuntimeException("User not found."));
        if (user.getRole() == Role.ROLE_CITIZEN) {
            throw new org.springframework.security.access.AccessDeniedException("Citizen password changes are not supported in the simplified login flow.");
        }
        if (currentPassword == null || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new RuntimeException("Current password is incorrect.");
        }
        if (newPassword == null || newPassword.length() < 12) {
            throw new IllegalArgumentException("New administrator password must contain at least 12 characters.");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }

    public AuthResponse citizenRegister(RegisterRequest req) {
        if (req.getName() == null || req.getName().trim().length() < 2) {
            throw new RuntimeException("Please enter your full name.");
        }
        String mobile = normalizeMobile(req.getMobile());
        if (!mobile.matches("[6-9][0-9]{9}")) {
            throw new RuntimeException("Enter a valid 10-digit Indian mobile number.");
        }
        if (req.getResidentialAddress() == null || req.getResidentialAddress().trim().length() < 5) {
            throw new RuntimeException("Please enter your residential address.");
        }
        if (userRepository.existsByMobile(mobile)) {
            throw new RuntimeException("This mobile number is already registered. Please log in.");
        }
        // The citizen's random, undisclosed password keeps the legacy non-null DB column
        // compatible. Citizens authenticate only through the simplified name + mobile flow.
        String internalSecret = java.util.UUID.randomUUID().toString() + java.util.UUID.randomUUID();
        User user = new User(req.getName().trim(), null, mobile,
                passwordEncoder.encode(internalSecret), Role.ROLE_CITIZEN);
        user.setResidentialAddress(req.getResidentialAddress().trim());
        userRepository.save(user);
        return createAuthResponse(user);
    }

    public AuthResponse citizenLogin(LoginRequest req) {
        String mobile = normalizeMobile(req.getMobile());
        if (req.getName() == null || req.getName().trim().isEmpty() || !mobile.matches("[6-9][0-9]{9}")) {
            throw new RuntimeException("Enter your registered full name and 10-digit mobile number.");
        }
        User user = userRepository.findFirstByNameIgnoreCaseAndMobile(req.getName().trim(), mobile)
                .orElseThrow(() -> new RuntimeException("No citizen account matches those details."));
        if (user.getRole() != Role.ROLE_CITIZEN || "BLOCKED".equalsIgnoreCase(user.getAccountStatus())) {
            throw new RuntimeException("This citizen account cannot sign in.");
        }
        return createAuthResponse(user);
    }

    private String normalizeMobile(String mobile) {
        return mobile == null ? "" : mobile.replaceAll("[^0-9]", "");
    }

    private AuthResponse createAuthResponse(User user) {
        String subject = user.getEmail() != null ? user.getEmail() : user.getMobile();
        String token = jwtUtils.generateJwtToken(subject, user.getRole().name());
        Long deptId = user.getDepartment() != null ? user.getDepartment().getId() : null;
        String deptName = user.getDepartment() != null ? user.getDepartment().getName() : null;
        return new AuthResponse(token, user.getId(), user.getName(), user.getEmail(), user.getMobile(),
                user.getResidentialAddress(), user.getRole().name(), deptId, deptName);
    }

}
