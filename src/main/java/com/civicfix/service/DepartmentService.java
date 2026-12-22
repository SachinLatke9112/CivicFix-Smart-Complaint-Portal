package com.civicfix.service;

import com.civicfix.dto.DepartmentForm;
import com.civicfix.entity.Department;
import com.civicfix.exception.ResourceNotFoundException;
import com.civicfix.repository.DepartmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Manages municipal departments for complaint assignment.
 * Uses soft activate/deactivate instead of hard delete so historical complaints stay intact.
 */
@Service
public class DepartmentService {

    private final DepartmentRepository departmentRepository;

    public DepartmentService(DepartmentRepository departmentRepository) {
        this.departmentRepository = departmentRepository;
    }

    @Transactional(readOnly = true)
    public List<Department> getAllDepartments() {
        return departmentRepository.findAllByOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public List<Department> getActiveDepartments() {
        return departmentRepository.findByActiveTrueOrderByNameAsc();
    }

    @Transactional(readOnly = true)
    public long countActiveDepartments() {
        return departmentRepository.findByActiveTrueOrderByNameAsc().size();
    }

    @Transactional(readOnly = true)
    public Department getById(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found."));
    }

    @Transactional
    public Department createDepartment(DepartmentForm form) {
        String cleanName = form.getName().trim();
        if (departmentRepository.existsByNameIgnoreCase(cleanName)) {
            throw new IllegalArgumentException("A department named '" + cleanName + "' already exists.");
        }

        Department department = new Department(
                cleanName,
                normalizeOptional(form.getDescription()),
                normalizeOptional(form.getContactEmail())
        );
        return departmentRepository.save(department);
    }

    @Transactional
    public Department updateDepartment(Long id, DepartmentForm form) {
        Department department = getById(id);
        String cleanName = form.getName().trim();

        Optional<Department> existing = departmentRepository.findByNameIgnoreCase(cleanName);
        if (existing.isPresent() && !existing.get().getId().equals(id)) {
            throw new IllegalArgumentException("Another department named '" + cleanName + "' already exists.");
        }

        department.setName(cleanName);
        department.setDescription(normalizeOptional(form.getDescription()));
        department.setContactEmail(normalizeOptional(form.getContactEmail()));
        return departmentRepository.save(department);
    }

    @Transactional
    public Department toggleActive(Long id) {
        Department department = getById(id);
        department.setActive(!department.isActive());
        return departmentRepository.save(department);
    }

    private String normalizeOptional(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
