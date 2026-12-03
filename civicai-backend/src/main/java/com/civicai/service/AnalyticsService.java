package com.civicai.service;

import com.civicai.dto.AnalyticsDTOs.*;
import com.civicai.entity.Complaint;
import com.civicai.entity.Department;
import com.civicai.entity.Resolution;
import com.civicai.enums.ComplaintStatus;
import com.civicai.enums.PriorityLevel;
import com.civicai.repository.ComplaintRepository;
import com.civicai.repository.DepartmentRepository;
import com.civicai.repository.ResolutionRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {
    @Autowired private ComplaintRepository complaintRepository;
    @Autowired private DepartmentRepository departmentRepository;
    @Autowired private ResolutionRepository resolutionRepository;

    public DepartmentAnalyticsDTO getDepartmentAnalytics(Long departmentId) {
        List<Complaint> complaints;
        String deptName;
        if (departmentId == null) {
            complaints = complaintRepository.findAll();
            deptName = "All Departments";
        } else {
            Department dept = departmentRepository.findById(departmentId).orElse(null);
            deptName = dept != null ? dept.getName() : "Department";
            complaints = complaintRepository.findByDepartmentIdOrderByCreatedAtDesc(departmentId);
        }

        DepartmentAnalyticsDTO dto = new DepartmentAnalyticsDTO();
        dto.setDepartmentName(deptName);
        dto.setTotalIssues(complaints.size());
        long newIssues = complaints.stream().filter(c -> c.getStatus() == ComplaintStatus.SUBMITTED || c.getStatus() == ComplaintStatus.AI_ANALYZED || c.getStatus() == ComplaintStatus.ASSIGNED).count();
        long inProgress = complaints.stream().filter(c -> c.getStatus() == ComplaintStatus.IN_PROGRESS || c.getStatus() == ComplaintStatus.ACKNOWLEDGED || c.getStatus() == ComplaintStatus.REOPENED).count();
        long critical = complaints.stream().filter(c -> c.getPriority() == PriorityLevel.CRITICAL && c.getStatus() != ComplaintStatus.RESOLVED && c.getStatus() != ComplaintStatus.VERIFIED).count();
        long resolved = complaints.stream().filter(c -> c.getStatus() == ComplaintStatus.RESOLVED || c.getStatus() == ComplaintStatus.VERIFIED).count();
        long verified = complaints.stream().filter(c -> c.getStatus() == ComplaintStatus.VERIFIED).count();
        long duplicates = complaints.stream().filter(c -> c.getStatus() == ComplaintStatus.DUPLICATE).count();
        long falseSpam = complaints.stream().filter(c -> c.getStatus() == ComplaintStatus.FALSE_SPAM).count();
        dto.setNewIssues(newIssues);
        dto.setInProgressIssues(inProgress);
        dto.setCriticalIssues(critical);
        dto.setResolvedIssues(resolved);
        dto.setDuplicateCount(duplicates);
        dto.setFalseSpamCount(falseSpam);
        dto.setResolutionRatePercentage(roundPercent(resolved, complaints.size()));
        dto.setCitizenVerificationRatePercentage(roundPercent(verified, resolved));
        dto.setSatisfactionRating(0.0); // No satisfaction rating is collected by the current data model.

        List<Resolution> resolutions = resolutionRepository.findAll().stream()
                .filter(r -> departmentId == null || (r.getComplaint().getDepartment() != null
                        && departmentId.equals(r.getComplaint().getDepartment().getId())))
                .filter(r -> r.getComplaint().getCreatedAt() != null && r.getResolvedAt() != null)
                .toList();
        double averageDays = resolutions.isEmpty() ? 0.0 : resolutions.stream()
                .mapToLong(r -> Math.max(0, Duration.between(r.getComplaint().getCreatedAt(), r.getResolvedAt()).toHours()))
                .average().orElse(0.0) / 24.0;
        dto.setAvgResolutionTimeDays(Math.round(averageDays * 100.0) / 100.0);

        dto.setIssuesByCategory(complaints.stream().collect(Collectors.groupingBy(c -> c.getCategory().getName(), Collectors.counting())));
        dto.setIssuesByPriority(complaints.stream().collect(Collectors.groupingBy(c -> c.getPriority().name(), Collectors.counting())));
        dto.setIssuesByStatus(complaints.stream().collect(Collectors.groupingBy(c -> c.getStatus().name(), Collectors.counting())));
        dto.setHotspots(buildHotspots(complaints));
        dto.setRecurringIssues(buildRecurringIssues(complaints));
        return dto;
    }

    private double roundPercent(long numerator, long denominator) {
        if (denominator == 0) return 0.0;
        return Math.round((numerator * 10000.0 / denominator)) / 100.0;
    }

    private List<HotspotDTO> buildHotspots(List<Complaint> complaints) {
        Map<String, List<Complaint>> groups = complaints.stream()
                .filter(c -> c.getLatitude() != null && c.getLongitude() != null)
                .collect(Collectors.groupingBy(c -> String.format(Locale.ROOT, "%.3f,%.3f", c.getLatitude(), c.getLongitude())));
        List<HotspotDTO> result = new ArrayList<>();
        for (List<Complaint> group : groups.values()) {
            if (group.size() < 2) continue;
            double lat = group.stream().mapToDouble(Complaint::getLatitude).average().orElse(0);
            double lon = group.stream().mapToDouble(Complaint::getLongitude).average().orElse(0);
            String category = group.stream().collect(Collectors.groupingBy(c -> c.getCategory().getName(), Collectors.counting()))
                    .entrySet().stream().max(Map.Entry.comparingByValue()).map(Map.Entry::getKey).orElse("Civic Issue");
            String risk = group.stream().anyMatch(c -> c.getPriority() == PriorityLevel.CRITICAL) ? "CRITICAL"
                    : group.stream().anyMatch(c -> c.getPriority() == PriorityLevel.HIGH) ? "HIGH" : "MEDIUM";
            result.add(new HotspotDTO(group.get(0).getAddress(), lat, lon, group.size(), category, risk));
        }
        result.sort(Comparator.comparingInt(HotspotDTO::getComplaintCount).reversed());
        return result.stream().limit(10).toList();
    }

    private List<RecurringIssueDTO> buildRecurringIssues(List<Complaint> complaints) {
        Map<String, List<Complaint>> groups = complaints.stream().collect(Collectors.groupingBy(c ->
                (c.getAddress() == null ? "Unknown location" : c.getAddress().trim().toLowerCase(Locale.ROOT))
                        + "|" + c.getCategory().getName()));
        List<RecurringIssueDTO> result = new ArrayList<>();
        for (List<Complaint> group : groups.values()) {
            if (group.size() < 2) continue;
            Complaint first = group.get(0);
            result.add(new RecurringIssueDTO(first.getAddress(), first.getCategory().getName(), group.size(),
                    "All recorded reports", "Review repeated reports at this location and inspect the underlying cause."));
        }
        result.sort(Comparator.comparingInt(RecurringIssueDTO::getHistoricalCount).reversed());
        return result.stream().limit(10).toList();
    }
}
