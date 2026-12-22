package com.civicfix.service;

import com.civicfix.dto.ReportSummary;
import com.civicfix.entity.Complaint;
import com.civicfix.entity.enums.ComplaintCategory;
import com.civicfix.entity.enums.ComplaintPriority;
import com.civicfix.entity.enums.ComplaintStatus;
import com.civicfix.repository.ComplaintRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Generates summary statistics and CSV exports for the Administrator Reports module.
 * Uses pure Java (no external reporting libraries required).
 */
@Service
public class ReportService {

    private static final DateTimeFormatter CSV_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ComplaintRepository complaintRepository;

    public ReportService(ComplaintRepository complaintRepository) {
        this.complaintRepository = complaintRepository;
    }

    @Transactional(readOnly = true)
    public ReportSummary buildSummary(LocalDate fromDate, LocalDate toDate, Long departmentId) {
        List<Complaint> complaints = loadFilteredComplaints(fromDate, toDate, departmentId);

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ComplaintStatus s : ComplaintStatus.values()) {
            byStatus.put(s.getDisplayName(), 0L);
        }

        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (ComplaintCategory cat : ComplaintCategory.values()) {
            byCategory.put(cat.getDisplayName(), 0L);
        }

        Map<String, Long> byPriority = new LinkedHashMap<>();
        for (ComplaintPriority p : ComplaintPriority.values()) {
            byPriority.put(p.getDisplayName(), 0L);
        }

        Map<String, Long> byDepartment = new LinkedHashMap<>();

        long resolvedCount = 0;
        long rejectedCount = 0;

        for (Complaint c : complaints) {
            byStatus.merge(c.getStatus().getDisplayName(), 1L, Long::sum);
            byCategory.merge(c.getCategory().getDisplayName(), 1L, Long::sum);
            byPriority.merge(c.getPriority().getDisplayName(), 1L, Long::sum);

            String deptName = (c.getDepartment() != null) ? c.getDepartment().getName() : "Unassigned";
            byDepartment.merge(deptName, 1L, Long::sum);

            if (c.getStatus() == ComplaintStatus.RESOLVED) {
                resolvedCount++;
            } else if (c.getStatus() == ComplaintStatus.REJECTED) {
                rejectedCount++;
            }
        }

        long total = complaints.size();
        long pendingCount = total - resolvedCount - rejectedCount;
        double resolutionRate = total > 0 ? Math.round((resolvedCount * 1000.0) / total) / 10.0 : 0.0;

        return new ReportSummary(
                total,
                resolvedCount,
                pendingCount,
                rejectedCount,
                resolutionRate,
                byStatus,
                byCategory,
                byPriority,
                byDepartment,
                complaints
        );
    }

    @Transactional(readOnly = true)
    public byte[] generateCsv(LocalDate fromDate, LocalDate toDate, Long departmentId) {
        List<Complaint> complaints = loadFilteredComplaints(fromDate, toDate, departmentId);

        StringBuilder csv = new StringBuilder();
        csv.append("Tracking Code,Title,Category,Location,Department,Citizen Name,Citizen Email,Priority,Status,Submitted At,Resolved At\n");

        for (Complaint c : complaints) {
            csv.append(escapeCsv(c.getTrackingCode())).append(',')
               .append(escapeCsv(c.getTitle())).append(',')
               .append(escapeCsv(c.getCategory().getDisplayName())).append(',')
               .append(escapeCsv(c.getLocation())).append(',')
               .append(escapeCsv(c.getDepartment() != null ? c.getDepartment().getName() : "Unassigned")).append(',')
               .append(escapeCsv(c.getCitizen().getFullName())).append(',')
               .append(escapeCsv(c.getCitizen().getEmail())).append(',')
               .append(escapeCsv(c.getPriority().getDisplayName())).append(',')
               .append(escapeCsv(c.getStatus().getDisplayName())).append(',')
               .append(escapeCsv(c.getCreatedAt().format(CSV_DATE_FORMAT))).append(',')
               .append(escapeCsv(c.getResolvedAt() != null ? c.getResolvedAt().format(CSV_DATE_FORMAT) : ""))
               .append('\n');
        }

        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private List<Complaint> loadFilteredComplaints(LocalDate fromDate, LocalDate toDate, Long departmentId) {
        LocalDateTime start = (fromDate != null) ? fromDate.atStartOfDay() : null;
        LocalDateTime end = (toDate != null) ? toDate.atTime(LocalTime.MAX) : null;
        return complaintRepository.findForReport(start, end, departmentId);
    }

    /**
     * Escapes quotes/commas/newlines and guards against CSV formula injection in Excel.
     */
    private String escapeCsv(String value) {
        if (value == null) {
            return "\"\"";
        }
        String sanitized = value;
        if (!sanitized.isEmpty()) {
            char first = sanitized.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                sanitized = "'" + sanitized;
            }
        }
        sanitized = sanitized.replace("\"", "\"\"");
        return "\"" + sanitized + "\"";
    }
}
