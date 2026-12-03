package com.civicai.controller;

import com.civicai.config.UserDetailsImpl;
import com.civicai.dto.AnalyticsDTOs.DepartmentAnalyticsDTO;
import com.civicai.enums.Role;
import com.civicai.service.AnalyticsService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
    @Autowired private AnalyticsService analyticsService;

    @GetMapping("/department")
    @PreAuthorize("hasAnyRole('DEPARTMENT_ADMIN','SUPER_ADMIN')")
    public ResponseEntity<DepartmentAnalyticsDTO> getDepartmentAnalytics(
            @AuthenticationPrincipal UserDetailsImpl principal,
            @RequestParam(required = false) Long deptId) {
        Long effectiveDeptId = deptId;
        if (principal.getUser().getRole() == Role.ROLE_DEPARTMENT_ADMIN) {
            if (principal.getUser().getDepartment() == null) {
                throw new org.springframework.security.access.AccessDeniedException("Administrator has no department assignment.");
            }
            effectiveDeptId = principal.getUser().getDepartment().getId();
        }
        return ResponseEntity.ok(analyticsService.getDepartmentAnalytics(effectiveDeptId));
    }
}
