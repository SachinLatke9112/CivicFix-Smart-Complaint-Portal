package com.civicfix.controller;

import com.civicfix.dto.ComplaintUpdateForm;
import com.civicfix.entity.Complaint;
import com.civicfix.entity.ComplaintHistory;
import com.civicfix.entity.Department;
import com.civicfix.entity.User;
import com.civicfix.entity.enums.ComplaintPriority;
import com.civicfix.entity.enums.ComplaintStatus;
import com.civicfix.entity.enums.Role;
import com.civicfix.repository.UserRepository;
import com.civicfix.service.ComplaintService;
import com.civicfix.service.DepartmentService;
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

import java.util.ArrayList;
import java.util.List;

/**
 * Handles Administrator portal: dashboard, searchable complaint list,
 * department assignment, status/priority updates, and audit trail history.
 */
@Controller
@RequestMapping("/admin")
public class AdminController {

    private final UserService userService;
    private final UserRepository userRepository;
    private final ComplaintService complaintService;
    private final DepartmentService departmentService;

    public AdminController(UserService userService,
                           UserRepository userRepository,
                           ComplaintService complaintService,
                           DepartmentService departmentService) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.complaintService = complaintService;
        this.departmentService = departmentService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        User admin = userService.getByEmail(authentication.getName());
        long totalCitizens = userRepository.countByRole(Role.CITIZEN);
        long activeDepartments = departmentService.countActiveDepartments();

        model.addAttribute("pageTitle", "Admin Dashboard");
        model.addAttribute("currentUser", admin);
        model.addAttribute("stats", complaintService.getAdminStats(totalCitizens, activeDepartments));
        model.addAttribute("recentComplaints", complaintService.getRecentComplaintsForAdmin(8));
        return "admin/dashboard";
    }

    @GetMapping("/complaints")
    public String listComplaints(@RequestParam(required = false) ComplaintStatus status,
                                 @RequestParam(required = false) ComplaintPriority priority,
                                 @RequestParam(required = false) Long departmentId,
                                 @RequestParam(name = "q", required = false) String query,
                                 Model model) {
        List<Complaint> complaints = complaintService.getAdminComplaints(status, priority, departmentId, query);

        model.addAttribute("pageTitle", "All Complaints");
        model.addAttribute("complaints", complaints);
        model.addAttribute("statuses", ComplaintStatus.values());
        model.addAttribute("priorities", ComplaintPriority.values());
        model.addAttribute("departments", departmentService.getAllDepartments());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("selectedPriority", priority);
        model.addAttribute("selectedDepartmentId", departmentId);
        model.addAttribute("query", query == null ? "" : query);
        return "admin/complaints";
    }

    @GetMapping("/complaints/{id}")
    public String viewComplaint(@PathVariable Long id, Model model) {
        Complaint complaint = complaintService.getAdminComplaintDetail(id);
        ComplaintUpdateForm form = new ComplaintUpdateForm();
        form.setDepartmentId(complaint.getDepartment() != null ? complaint.getDepartment().getId() : null);
        form.setStatus(complaint.getStatus());
        form.setPriority(complaint.getPriority());

        populateDetailModel(model, complaint, form);
        return "admin/complaint-detail";
    }

    @PostMapping("/complaints/{id}")
    public String updateComplaint(@PathVariable Long id,
                                  @Valid @ModelAttribute("updateForm") ComplaintUpdateForm form,
                                  BindingResult bindingResult,
                                  Authentication authentication,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            Complaint complaint = complaintService.getAdminComplaintDetail(id);
            populateDetailModel(model, complaint, form);
            return "admin/complaint-detail";
        }

        User admin = userService.getByEmail(authentication.getName());
        Complaint updated = complaintService.updateComplaintByAdmin(id, form, admin);
        redirectAttributes.addFlashAttribute("successMessage",
                "Complaint " + updated.getTrackingCode() + " updated successfully.");
        return "redirect:/admin/complaints/" + id;
    }

    private void populateDetailModel(Model model, Complaint complaint, ComplaintUpdateForm form) {
        List<ComplaintHistory> history = complaintService.getHistoryForComplaint(complaint);
        List<Department> selectableDepartments = new ArrayList<>(departmentService.getActiveDepartments());

        // Keep the complaint's current department selectable even if it was later deactivated
        Department currentDept = complaint.getDepartment();
        if (currentDept != null && selectableDepartments.stream().noneMatch(d -> d.getId().equals(currentDept.getId()))) {
            selectableDepartments.add(currentDept);
        }

        model.addAttribute("pageTitle", complaint.getTrackingCode() + " - Manage");
        model.addAttribute("complaint", complaint);
        model.addAttribute("updateForm", form);
        model.addAttribute("history", history);
        model.addAttribute("departments", selectableDepartments);
        model.addAttribute("statuses", ComplaintStatus.values());
        model.addAttribute("priorities", ComplaintPriority.values());
    }
}
