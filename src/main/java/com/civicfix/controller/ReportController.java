package com.civicfix.controller;

import com.civicfix.dto.ReportSummary;
import com.civicfix.service.DepartmentService;
import com.civicfix.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

/**
 * Serves summary analytics reports and downloadable CSV exports for Administrators.
 */
@Controller
@RequestMapping("/admin/reports")
public class ReportController {

    private final ReportService reportService;
    private final DepartmentService departmentService;

    public ReportController(ReportService reportService, DepartmentService departmentService) {
        this.reportService = reportService;
        this.departmentService = departmentService;
    }

    @GetMapping
    public String viewReports(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                              @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                              @RequestParam(required = false) Long departmentId,
                              Model model) {
        if (from != null && to != null && from.isAfter(to)) {
            model.addAttribute("errorMessage", "'From Date' cannot be after 'To Date'.");
            from = null;
            to = null;
        }

        ReportSummary summary = reportService.buildSummary(from, to, departmentId);

        model.addAttribute("pageTitle", "Reports & Analytics");
        model.addAttribute("summary", summary);
        model.addAttribute("departments", departmentService.getAllDepartments());
        model.addAttribute("from", from);
        model.addAttribute("to", to);
        model.addAttribute("selectedDepartmentId", departmentId);
        return "admin/reports";
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportCsv(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                            @RequestParam(required = false) Long departmentId) {
        if (from != null && to != null && from.isAfter(to)) {
            from = null;
            to = null;
        }

        byte[] csvBytes = reportService.generateCsv(from, to, departmentId);
        String filename = "civicfix-report-" + LocalDate.now() + ".csv";

        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"")
                .contentType(MediaType.parseMediaType("text/csv; charset=UTF-8"))
                .body(csvBytes);
    }
}
