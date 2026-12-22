package com.civicfix.controller;

import com.civicfix.dto.OfficerCreateForm;
import com.civicfix.entity.User;
import com.civicfix.service.DepartmentService;
import com.civicfix.service.UserService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Allows Administrators to create and enable/disable Department Officer accounts
 * linked to specific municipal departments (e.g., Traffic Control, Water Supply).
 */
@Controller
@RequestMapping("/admin/officers")
public class AdminOfficerController {

    private final UserService userService;
    private final DepartmentService departmentService;

    public AdminOfficerController(UserService userService, DepartmentService departmentService) {
        this.userService = userService;
        this.departmentService = departmentService;
    }

    @GetMapping
    public String listOfficers(Model model) {
        model.addAttribute("pageTitle", "Department Officers");
        model.addAttribute("officers", userService.getAllOfficers());
        model.addAttribute("departments", departmentService.getActiveDepartments());
        model.addAttribute("officerForm", new OfficerCreateForm());
        return "admin/officers";
    }

    @PostMapping
    public String createOfficer(@Valid @ModelAttribute("officerForm") OfficerCreateForm form,
                                BindingResult bindingResult,
                                Model model,
                                RedirectAttributes redirectAttributes) {
        if (userService.emailExists(form.getEmail())) {
            bindingResult.rejectValue("email", "email.duplicate", "An account with this email already exists.");
        }

        if (bindingResult.hasErrors()) {
            model.addAttribute("pageTitle", "Department Officers");
            model.addAttribute("officers", userService.getAllOfficers());
            model.addAttribute("departments", departmentService.getActiveDepartments());
            return "admin/officers";
        }

        User created = userService.createOfficer(form);
        redirectAttributes.addFlashAttribute("successMessage",
                "Officer account created for " + created.getFullName() + " (" + created.getEmail() + ").");
        return "redirect:/admin/officers";
    }

    @PostMapping("/{id}/toggle")
    public String toggleOfficer(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        User updated = userService.toggleOfficerEnabled(id);
        String state = updated.isEnabled() ? "enabled" : "disabled";
        redirectAttributes.addFlashAttribute("successMessage",
                "Officer account '" + updated.getFullName() + "' has been " + state + ".");
        return "redirect:/admin/officers";
    }
}
