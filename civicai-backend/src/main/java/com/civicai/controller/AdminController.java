package com.civicai.controller;

import com.civicai.config.UserDetailsImpl;
import com.civicai.dto.ComplaintDTOs.*;
import com.civicai.service.AdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired
    private AdminService adminService;

    @PostMapping("/complaints/{id}/flag")
    @PreAuthorize("hasRole('DEPARTMENT_ADMIN') or hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, String>> flagComplaint(
            @AuthenticationPrincipal UserDetailsImpl userDetails,
            @PathVariable Long id,
            @RequestBody FlagRequestDTO dto) {
        adminService.flagComplaint(id, userDetails.getUser().getId(), dto);
        return ResponseEntity.ok(Map.of("message", "Complaint flagged successfully"));
    }

    @GetMapping("/administrators")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<java.util.List<Map<String, Object>>> listAdministrators() {
        return ResponseEntity.ok(adminService.listDepartmentAdmins());
    }

    @PostMapping("/administrators")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> createAdministrator(@RequestBody CreateAdminRequest request) {
        return ResponseEntity.ok(adminService.createDepartmentAdmin(request.getName(), request.getEmail(),
                request.getMobile(), request.getPassword(), request.getDepartmentId()));
    }

    public static class CreateAdminRequest {
        private String name;
        private String email;
        private String mobile;
        private String password;
        private Long departmentId;
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getMobile() { return mobile; }
        public void setMobile(String mobile) { this.mobile = mobile; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        public Long getDepartmentId() { return departmentId; }
        public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    }

    @GetMapping("/users")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<java.util.List<Map<String, Object>>> listCitizens() {
        return ResponseEntity.ok(adminService.listCitizens());
    }

    @GetMapping("/users/{id}/risk")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, Object>> getUserReliability(@PathVariable Long id) {
        return ResponseEntity.ok(adminService.getUserReliability(id));
    }

    @PostMapping("/users/{id}/block")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, String>> blockUser(
            @AuthenticationPrincipal UserDetailsImpl userDetails,
            @PathVariable Long id,
            @RequestBody BlockUserRequestDTO dto) {
        adminService.blockUser(id, userDetails.getUser().getId(), dto.getReason());
        return ResponseEntity.ok(Map.of("message", "User blocked successfully"));
    }

    @PostMapping("/users/{id}/unblock")
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    public ResponseEntity<Map<String, String>> unblockUser(
            @AuthenticationPrincipal UserDetailsImpl userDetails,
            @PathVariable Long id) {
        adminService.unblockUser(id, userDetails.getUser().getId());
        return ResponseEntity.ok(Map.of("message", "User unblocked successfully"));
    }
}
