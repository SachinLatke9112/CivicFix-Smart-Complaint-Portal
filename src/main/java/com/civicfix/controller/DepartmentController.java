package com.civicfix.controller;

import com.civicfix.dto.DepartmentForm;
import com.civicfix.entity.Department;
import com.civicfix.service.DepartmentService;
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
 * Admin CRUD controller for municipal departments.
 */
@Controller
@RequestMapping("/admin/departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    public DepartmentController(DepartmentService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping
    public String listDepartments(Model model) {
        model.addAttribute("pageTitle", "Manage Departments");
        model.addAttribute("departments", departmentService.getAllDepartments());
        model.addAttribute("departmentForm", new DepartmentForm());
        model.addAttribute("editMode", false);
        return "admin/departments";
    }

    @PostMapping
    public String createDepartment(@Valid @ModelAttribute("departmentForm") DepartmentForm form,
                                   BindingResult bindingResult,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        if (bindingResult.hasErrors()) {
            return reloadPage(model, false);
        }

        try {
            Department created = departmentService.createDepartment(form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Department '" + created.getName() + "' added successfully.");
            return "redirect:/admin/departments";
        } catch (IllegalArgumentException ex) {
            bindingResult.rejectValue("name", "department.duplicate", ex.getMessage());
            return reloadPage(model, false);
        }
    }

    @GetMapping("/{id}/edit")
    public String editDepartmentForm(@PathVariable Long id, Model model) {
        Department dept = departmentService.getById(id);
        DepartmentForm form = new DepartmentForm();
        form.setId(dept.getId());
        form.setName(dept.getName());
        form.setDescription(dept.getDescription());
        form.setContactEmail(dept.getContactEmail());

        model.addAttribute("pageTitle", "Edit Department");
        model.addAttribute("departments", departmentService.getAllDepartments());
        model.addAttribute("departmentForm", form);
        model.addAttribute("editMode", true);
        return "admin/departments";
    }

    @PostMapping("/{id}")
    public String updateDepartment(@PathVariable Long id,
                                   @Valid @ModelAttribute("departmentForm") DepartmentForm form,
                                   BindingResult bindingResult,
                                   Model model,
                                   RedirectAttributes redirectAttributes) {
        form.setId(id);
        if (bindingResult.hasErrors()) {
            return reloadPage(model, true);
        }

        try {
            Department updated = departmentService.updateDepartment(id, form);
            redirectAttributes.addFlashAttribute("successMessage",
                    "Department '" + updated.getName() + "' updated successfully.");
            return "redirect:/admin/departments";
        } catch (IllegalArgumentException ex) {
            bindingResult.rejectValue("name", "department.duplicate", ex.getMessage());
            return reloadPage(model, true);
        }
    }

    @PostMapping("/{id}/toggle")
    public String toggleDepartment(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        Department updated = departmentService.toggleActive(id);
        String state = updated.isActive() ? "activated" : "deactivated";
        redirectAttributes.addFlashAttribute("successMessage",
                "Department '" + updated.getName() + "' " + state + ".");
        return "redirect:/admin/departments";
    }

    private String reloadPage(Model model, boolean editMode) {
        model.addAttribute("pageTitle", editMode ? "Edit Department" : "Manage Departments");
        model.addAttribute("departments", departmentService.getAllDepartments());
        model.addAttribute("editMode", editMode);
        return "admin/departments";
    }
}
