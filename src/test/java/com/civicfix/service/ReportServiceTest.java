package com.civicfix.service;

import com.civicfix.dto.ReportSummary;
import com.civicfix.entity.Complaint;
import com.civicfix.entity.Department;
import com.civicfix.entity.User;
import com.civicfix.entity.enums.ComplaintCategory;
import com.civicfix.entity.enums.ComplaintPriority;
import com.civicfix.entity.enums.ComplaintStatus;
import com.civicfix.entity.enums.Role;
import com.civicfix.repository.ComplaintRepository;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ReportServiceTest {

    @Test
    void buildsAccurateSummaryAndCsvExport() {
        ComplaintRepository repo = mock(ComplaintRepository.class);
        ReportService service = new ReportService(repo);

        User citizen = new User("Aarav Patel", "aarav@example.com", "hashed", null, Role.CITIZEN);
        Department roads = new Department("Roads", "Roads dept", "roads@civicfix.local");

        Complaint c1 = new Complaint();
        c1.setTrackingCode("CFX-2026-0001");
        c1.setTitle("=CMD|Pothole, \"Large\"");
        c1.setCategory(ComplaintCategory.ROADS);
        c1.setLocation("Main Street");
        c1.setDepartment(roads);
        c1.setCitizen(citizen);
        c1.setPriority(ComplaintPriority.HIGH);
        c1.setStatus(ComplaintStatus.RESOLVED);
        c1.setCreatedAt(LocalDateTime.of(2026, 12, 20, 10, 0));
        c1.setResolvedAt(LocalDateTime.of(2026, 12, 21, 15, 30));

        Complaint c2 = new Complaint();
        c2.setTrackingCode("CFX-2026-0002");
        c2.setTitle("Broken streetlight");
        c2.setCategory(ComplaintCategory.STREETLIGHTS);
        c2.setLocation("Park Avenue");
        c2.setDepartment(null);
        c2.setCitizen(citizen);
        c2.setPriority(ComplaintPriority.MEDIUM);
        c2.setStatus(ComplaintStatus.SUBMITTED);
        c2.setCreatedAt(LocalDateTime.of(2026, 12, 22, 9, 0));

        when(repo.findForReport(any(), any(), any())).thenReturn(List.of(c1, c2));

        ReportSummary summary = service.buildSummary(null, null, null);
        assertEquals(2, summary.getTotalComplaints());
        assertEquals(1, summary.getResolvedCount());
        assertEquals(1, summary.getPendingCount());
        assertEquals(50.0, summary.getResolutionRate());
        assertEquals(1L, summary.getByDepartment().get("Roads"));
        assertEquals(1L, summary.getByDepartment().get("Unassigned"));

        String csv = new String(service.generateCsv(null, null, null), StandardCharsets.UTF_8);
        assertTrue(csv.contains("Tracking Code,Title,Category"));
        // Verify formula injection prefix (') and doubled quotes ("")
        assertTrue(csv.contains("\"'=CMD|Pothole, \"\"Large\"\"\""));
        assertTrue(csv.contains("\"Unassigned\""));
    }
}
