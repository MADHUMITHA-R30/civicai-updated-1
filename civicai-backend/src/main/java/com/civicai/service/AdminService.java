package com.civicai.service;

import com.civicai.dto.ComplaintDTOs.*;
import com.civicai.entity.*;
import com.civicai.enums.ComplaintStatus;
import com.civicai.enums.FlagType;
import com.civicai.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;

@Service
public class AdminService {

    @Autowired private UserRepository userRepository;
    @Autowired private ComplaintRepository complaintRepository;
    @Autowired private UserFlagRepository userFlagRepository;
    @Autowired private BlockedUserRepository blockedUserRepository;
    @Autowired private AuditLogRepository auditLogRepository;
    @Autowired private AIServiceClient aiServiceClient;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @Transactional
    public void flagComplaint(Long complaintId, Long adminId, FlagRequestDTO dto) {
        Complaint c = complaintRepository.findById(complaintId)
                .orElseThrow(() -> new RuntimeException("Complaint not found"));
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new RuntimeException("Admin not found"));

        if (admin.getRole() == com.civicai.enums.Role.ROLE_DEPARTMENT_ADMIN &&
                (admin.getDepartment() == null || c.getDepartment() == null ||
                 !admin.getDepartment().getId().equals(c.getDepartment().getId()))) {
            throw new org.springframework.security.access.AccessDeniedException("You can flag complaints only in your department.");
        }
        if (admin.getRole() == com.civicai.enums.Role.ROLE_CITIZEN) {
            throw new org.springframework.security.access.AccessDeniedException("Administrator access required.");
        }
        FlagType flagType = FlagType.valueOf(dto.getFlagType());
        UserFlag flag = new UserFlag(c.getCitizen(), c, flagType, dto.getReason(), admin);
        userFlagRepository.save(flag);

        if (flagType == FlagType.SPAM || flagType == FlagType.FALSE_PHOTO) {
            c.setStatus(ComplaintStatus.FALSE_SPAM);
            complaintRepository.save(c);
        }

        auditLogRepository.save(new AuditLog(admin, "FLAG_COMPLAINT", "Complaint", c.getId(), "Flagged complaint as " + flagType.name() + ". Reason: " + dto.getReason()));
    }

    @Transactional
    public Map<String, Object> createDepartmentAdmin(String name, String email, String mobile, String password, Long departmentId) {
        if (name == null || name.trim().length() < 2 || email == null || email.trim().isEmpty()
                || password == null || password.length() < 12 || departmentId == null) {
            throw new IllegalArgumentException("Name, email, department and a password of at least 12 characters are required.");
        }
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        String normalizedMobile = mobile == null || mobile.isBlank() ? null : mobile.replaceAll("[^0-9]", "");
        if (userRepository.existsByEmail(normalizedEmail) || (normalizedMobile != null && userRepository.existsByMobile(normalizedMobile))) {
            throw new IllegalArgumentException("An account with this email or mobile number already exists.");
        }
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new IllegalArgumentException("Selected department does not exist."));
        User admin = new User(name.trim(), normalizedEmail, normalizedMobile,
                passwordEncoder.encode(password), com.civicai.enums.Role.ROLE_DEPARTMENT_ADMIN);
        admin.setDepartment(department);
        admin = userRepository.save(admin);
        Map<String, Object> result = new HashMap<>();
        result.put("id", admin.getId());
        result.put("name", admin.getName());
        result.put("email", admin.getEmail());
        result.put("mobile", admin.getMobile());
        result.put("departmentId", department.getId());
        result.put("departmentName", department.getName());
        result.put("role", admin.getRole().name());
        return result;
    }

    public List<Map<String, Object>> listDepartmentAdmins() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (User admin : userRepository.findByRole(com.civicai.enums.Role.ROLE_DEPARTMENT_ADMIN)) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", admin.getId());
            row.put("name", admin.getName());
            row.put("email", admin.getEmail());
            row.put("mobile", admin.getMobile());
            row.put("departmentId", admin.getDepartment() == null ? null : admin.getDepartment().getId());
            row.put("departmentName", admin.getDepartment() == null ? "Unassigned" : admin.getDepartment().getName());
            row.put("accountStatus", admin.getAccountStatus());
            result.add(row);
        }
        return result;
    }

    public List<Map<String, Object>> listCitizens() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (User user : userRepository.findByRole(com.civicai.enums.Role.ROLE_CITIZEN)) {
            int total = (int) complaintRepository.countByCitizenId(user.getId());
            int verified = (int) complaintRepository.countByCitizenIdAndStatus(user.getId(), ComplaintStatus.VERIFIED);
            int falseCount = (int) complaintRepository.countByCitizenIdAndStatus(user.getId(), ComplaintStatus.FALSE_SPAM);
            Map<String, Object> risk = aiServiceClient.calculateUserRisk(total, verified, falseCount);
            Map<String, Object> row = new HashMap<>();
            row.put("id", user.getId());
            row.put("name", user.getName());
            row.put("mobile", user.getMobile());
            row.put("total", total);
            row.put("verified", verified);
            row.put("falseCount", falseCount);
            row.put("status", user.getAccountStatus());
            row.put("risk", risk.getOrDefault("risk_level", "LOW"));
            row.put("reliabilityScore", risk.getOrDefault("reliability_score", 100.0));
            result.add(row);
        }
        return result;
    }

    public Map<String, Object> getUserReliability(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        int totalSubmitted = (int) complaintRepository.countByCitizenId(userId);
        int verifiedCount = (int) complaintRepository.countByCitizenIdAndStatus(userId, ComplaintStatus.VERIFIED);
        int falseSpamCount = (int) complaintRepository.countByCitizenIdAndStatus(userId, ComplaintStatus.FALSE_SPAM);

        Map<String, Object> riskResult = aiServiceClient.calculateUserRisk(totalSubmitted, verifiedCount, falseSpamCount);

        Map<String, Object> response = new HashMap<>();
        response.put("userId", user.getId());
        response.put("userName", user.getName());
        response.put("userMobile", user.getMobile());
        response.put("totalSubmitted", totalSubmitted);
        response.put("verifiedCount", verifiedCount);
        response.put("falseSpamCount", falseSpamCount);
        response.put("accountStatus", user.getAccountStatus());
        response.putAll(riskResult);

        return response;
    }

    @Transactional
    public void blockUser(Long userId, Long adminId, String reason) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new RuntimeException("Admin not found"));
        if (user.getRole() != com.civicai.enums.Role.ROLE_CITIZEN || user.getId().equals(adminId)) {
            throw new IllegalArgumentException("This action can only block a citizen account.");
        }

        user.setAccountStatus("BLOCKED");
        userRepository.save(user);

        BlockedUser blockRecord = new BlockedUser(user, admin, reason);
        blockedUserRepository.save(blockRecord);

        auditLogRepository.save(new AuditLog(admin, "BLOCK_USER", "User", user.getId(), "Blocked citizen " + user.getName() + " (" + user.getMobile() + "). Reason: " + reason));
    }

    @Transactional
    public void unblockUser(Long userId, Long adminId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        User admin = userRepository.findById(adminId)
                .orElseThrow(() -> new RuntimeException("Super Admin not found"));
        if (user.getRole() != com.civicai.enums.Role.ROLE_CITIZEN) {
            throw new IllegalArgumentException("Only citizen accounts can be unblocked here.");
        }

        user.setAccountStatus("ACTIVE");
        userRepository.save(user);

        blockedUserRepository.findByUserIdAndUnblockedAtIsNull(userId).ifPresent(record -> {
            record.setUnblockedAt(LocalDateTime.now());
            blockedUserRepository.save(record);
        });

        auditLogRepository.save(new AuditLog(admin, "UNBLOCK_USER", "User", user.getId(), "Unblocked citizen " + user.getName()));
    }
}
