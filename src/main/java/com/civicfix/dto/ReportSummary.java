package com.civicfix.dto;

import com.civicfix.entity.Complaint;
import java.util.List;
import java.util.Map;

/**
 * Aggregated analytics and filtered complaint list for the Admin Reports page.
 */
public class ReportSummary {

    private final long totalComplaints;
    private final long resolvedCount;
    private final long pendingCount;
    private final long rejectedCount;
    private final double resolutionRate;
    private final Map<String, Long> byStatus;
    private final Map<String, Long> byCategory;
    private final Map<String, Long> byPriority;
    private final Map<String, Long> byDepartment;
    private final List<Complaint> complaints;

    public ReportSummary(long totalComplaints,
                         long resolvedCount,
                         long pendingCount,
                         long rejectedCount,
                         double resolutionRate,
                         Map<String, Long> byStatus,
                         Map<String, Long> byCategory,
                         Map<String, Long> byPriority,
                         Map<String, Long> byDepartment,
                         List<Complaint> complaints) {
        this.totalComplaints = totalComplaints;
        this.resolvedCount = resolvedCount;
        this.pendingCount = pendingCount;
        this.rejectedCount = rejectedCount;
        this.resolutionRate = resolutionRate;
        this.byStatus = byStatus;
        this.byCategory = byCategory;
        this.byPriority = byPriority;
        this.byDepartment = byDepartment;
        this.complaints = complaints;
    }

    public long getTotalComplaints() {
        return totalComplaints;
    }

    public long getResolvedCount() {
        return resolvedCount;
    }

    public long getPendingCount() {
        return pendingCount;
    }

    public long getRejectedCount() {
        return rejectedCount;
    }

    public double getResolutionRate() {
        return resolutionRate;
    }

    public Map<String, Long> getByStatus() {
        return byStatus;
    }

    public Map<String, Long> getByCategory() {
        return byCategory;
    }

    public Map<String, Long> getByPriority() {
        return byPriority;
    }

    public Map<String, Long> getByDepartment() {
        return byDepartment;
    }

    public List<Complaint> getComplaints() {
        return complaints;
    }
}
