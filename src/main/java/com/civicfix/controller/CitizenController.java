package com.civicfix.controller;

import com.civicfix.dto.ComplaintCreateForm;
import com.civicfix.entity.Complaint;
import com.civicfix.entity.ComplaintHistory;
import com.civicfix.entity.User;
import com.civicfix.entity.enums.ComplaintCategory;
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
 * Handles Citizen portal pages: dashboard, complaint submission,
 * personal complaint tracking list, and status timeline details.
 */
@Controller
@RequestMapping("/citizen")
public class CitizenController {

    private final UserService userService;
    private final ComplaintService complaintService;

    public CitizenController(UserService userService, ComplaintService complaintService) {
        this.userService = userService;
        this.complaintService = complaintService;
    }

    @GetMapping("/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        User citizen = userService.getByEmail(authentication.getName());
        model.addAttribute("pageTitle", "Citizen Dashboard");
        model.addAttribute("currentUser", citizen);
        model.addAttribute("stats", complaintService.getCitizenStats(citizen));
        model.addAttribute("recentComplaints", complaintService.getCitizenRecentComplaints(citizen, 5));
        return "citizen/dashboard";
    }

    @GetMapping("/complaints")
    public String myComplaints(@RequestParam(required = false) ComplaintStatus status,
                               @RequestParam(name = "q", required = false) String query,
                               Authentication authentication,
                               Model model) {
        User citizen = userService.getByEmail(authentication.getName());
        List<Complaint> complaints = complaintService.getCitizenComplaints(citizen, status, query);

        model.addAttribute("pageTitle", "My Complaints");
        model.addAttribute("complaints", complaints);
        model.addAttribute("statuses", ComplaintStatus.values());
        model.addAttribute("selectedStatus", status);
        model.addAttribute("query", query == null ? "" : query);
        return "citizen/my-complaints";
    }

    @GetMapping("/complaints/new")
    public String showComplaintForm(Model model) {
        model.addAttribute("pageTitle", "Submit Complaint");
        model.addAttribute("complaintForm", new ComplaintCreateForm());
        model.addAttribute("categories", ComplaintCategory.values());
        return "citizen/submit-complaint";
    }

    @PostMapping("/complaints")
    public String submitComplaint(@Valid @ModelAttribute("complaintForm") ComplaintCreateForm form,
                                  BindingResult bindingResult,
                                  Authentication authentication,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "Submit Complaint");
            model.addAttribute("categories", ComplaintCategory.values());
            return "citizen/submit-complaint";
        }

        User citizen = userService.getByEmail(authentication.getName());

        try {
            Complaint created = complaintService.createComplaint(form, citizen);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Complaint submitted successfully! Your tracking code is " + created.getTrackingCode() + ".");
            return "redirect:/citizen/complaints/" + created.getId();
        } catch (IllegalArgumentException ex) {
            bindingResult.rejectValue("photo", "photo.invalid", ex.getMessage());
            model.addAttribute("pageTitle", "Submit Complaint");
            model.addAttribute("categories", ComplaintCategory.values());
            return "citizen/submit-complaint";
        }
    }

    @GetMapping("/complaints/{id}")
    public String complaintDetail(@PathVariable Long id,
                                  Authentication authentication,
                                  Model model) {
        User citizen = userService.getByEmail(authentication.getName());
        Complaint complaint = complaintService.getCitizenComplaintDetail(id, citizen);
        List<ComplaintHistory> history = complaintService.getHistoryForComplaint(complaint);

        model.addAttribute("pageTitle", complaint.getTrackingCode());
        model.addAttribute("complaint", complaint);
        model.addAttribute("history", history);
        return "citizen/complaint-detail";
    }
}
