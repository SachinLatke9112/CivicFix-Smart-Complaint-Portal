package com.civicfix.controller;

import com.civicfix.dto.OfficerUpdateForm;
import com.civicfix.entity.Complaint;
import com.civicfix.entity.ComplaintHistory;
import com.civicfix.entity.Department;
import com.civicfix.entity.User;
import com.civicfix.entity.enums.ComplaintStatus;
import com.civicfix.service.ComplaintService;
import com.civicfix.service.UserService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

/**
 * Portal for Department Officers (e.g., Traffic Control, Water Supply).
 * Every query is strictly scoped to the signed-in officer's assigned department.
 */
@Controller
@RequestMapping("/officer")
public class OfficerController {

    private static final List<ComplaintStatus> OFFICER_ALLOWED_STATUSES = List.of(
            ComplaintStatus.ASSIGNED,
            ComplaintStatus.IN_PROGRESS,
            ComplaintStatus.RESOLVED,
            ComplaintStatus.REJECTED
    );

    private final UserService userService;
    private final ComplaintService complaintService;

    public OfficerController(UserService userService, ComplaintService complaintService) {
        this.userService = userService;
        this.complaintService = complaintService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        User officer = userService.getByEmailWithDepartment(authentication.getName());
        Department dept = officer.getDepartment();

        model.addAttribute("pageTitle", "Officer Dashboard");
        model.addAttribute("currentUser", officer);
        model.addAttribute("department", dept);

        if (dept != null) {
            model.addAttribute("stats", complaintService.getOfficerStats(dept));
            model.addAttribute("recentComplaints", complaintService.getOfficerRecentComplaints(dept, 8));
        }
        return "officer/dashboard";
    }

    @GetMapping("/complaints")
    public String listComplaints(@RequestParam(required = false) ComplaintStatus status,
                                 @RequestParam(name = "q", required = false) String query,
                                 Authentication authentication,
                                 Model model) {
        User officer = userService.getByEmailWithDepartment(authentication.getName());
        Department dept = officer.getDepartment();

        List<Complaint> complaints = (dept != null)
                ? complaintService.getOfficerComplaints(dept, status, query)
                : List.of();

        model.addAttribute("pageTitle", "Department Queue");
        model.addAttribute("department", dept);
        model.addAttribute("complaints", complaints);
        model.addAttribute("statuses", ComplaintStatus.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("query", query == null ? "" : query);
        return "officer/complaints";
    }

    @GetMapping("/complaints/{id}")
    public String viewComplaint(@PathVariable Long id,
                                Authentication authentication,
                                Model model) {
        User officer = userService.getByEmailWithDepartment(authentication.getName());
        Complaint complaint = complaintService.getOfficerComplaintDetail(id, officer.getDepartment());

        OfficerUpdateForm form = new OfficerUpdateForm();
        form.setStatus(complaint.getStatus());

        populateDetailModel(model, complaint, officer.getDepartment(), form);
        return "officer/complaint-detail";
    }

    @PostMapping("/complaints/{id}")
    public String updateComplaint(@PathVariable Long id,
                                  @Valid @ModelAttribute("updateForm") OfficerUpdateForm form,
                                  BindingResult bindingResult,
                                  Authentication authentication,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        User officer = userService.getByEmailWithDepartment(authentication.getName());

        if (form.getStatus() != null && !OFFICER_ALLOWED_STATUSES.contains(form.getStatus())) {
            bindingResult.rejectValue("status", "status.invalid",
                    "Officers may only set status to Assigned, In Progress, Resolved, or Rejected.");
        }

        if (bindingResult.hasErrors()) {
            Complaint complaint = complaintService.getOfficerComplaintDetail(id, officer.getDepartment());
            populateDetailModel(model, complaint, officer.getDepartment(), form);
            return "officer/complaint-detail";
        }

        Complaint updated = complaintService.updateComplaintByOfficer(id, form, officer);
        redirectAttributes.addFlashAttribute("successMessage",
                "Complaint " + updated.getTrackingCode() + " updated to " + updated.getStatus().getDisplayName() + ".");
        return "redirect:/officer/complaints/" + id;
    }

    private void populateDetailModel(Model model,
                                     Complaint complaint,
                                     Department department,
                                     OfficerUpdateForm form) {
        List<ComplaintHistory> history = complaintService.getHistoryForComplaint(complaint);
        model.addAttribute("pageTitle", complaint.getTrackingCode() + " - " + department.getName());
        model.addAttribute("complaint", complaint);
        model.addAttribute("department", department);
        model.addAttribute("updateForm", form);
        model.addAttribute("history", history);
        model.addAttribute("allowedStatuses", OFFICER_ALLOWED_STATUSES);
    }
}
