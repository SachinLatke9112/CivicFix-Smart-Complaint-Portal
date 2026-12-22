package com.civicfix.service;

import com.civicfix.dto.OfficerCreateForm;
import com.civicfix.dto.RegisterRequest;
import com.civicfix.entity.Department;
import com.civicfix.entity.User;
import com.civicfix.entity.enums.Role;
import com.civicfix.exception.ResourceNotFoundException;
import com.civicfix.repository.DepartmentRepository;
import com.civicfix.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Handles user registration, officer management, and user lookups.
 */
@Service
public class UserService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository,
                       DepartmentRepository departmentRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User registerCitizen(RegisterRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        String phone = (request.getPhone() == null || request.getPhone().isBlank())
                ? null
                : request.getPhone().trim();

        User user = new User(
                request.getFullName().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.getPassword()),
                phone,
                Role.CITIZEN
        );

        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public User getByEmail(String email) {
        String normalizedEmail = email.trim().toLowerCase();
        return userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + normalizedEmail));
    }

    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }
        return userRepository.existsByEmail(email.trim().toLowerCase());
    }

    @Transactional(readOnly = true)
    public User getByEmailWithDepartment(String email) {
        String normalizedEmail = email.trim().toLowerCase();
        return userRepository.findByEmailWithDepartment(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found: " + normalizedEmail));
    }

    @Transactional(readOnly = true)
    public List<User> getAllOfficers() {
        return userRepository.findByRoleWithDepartment(Role.OFFICER);
    }

    @Transactional
    public User createOfficer(OfficerCreateForm form) {
        String normalizedEmail = form.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new IllegalArgumentException("An account with this email already exists.");
        }

        Department department = departmentRepository.findById(form.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Selected department not found."));

        String phone = (form.getPhone() == null || form.getPhone().isBlank())
                ? null
                : form.getPhone().trim();

        User officer = new User(
                form.getFullName().trim(),
                normalizedEmail,
                passwordEncoder.encode(form.getPassword()),
                phone,
                Role.OFFICER
        );
        officer.setDepartment(department);
        return userRepository.save(officer);
    }

    @Transactional
    public User toggleOfficerEnabled(Long officerId) {
        User officer = userRepository.findById(officerId)
                .orElseThrow(() -> new ResourceNotFoundException("Officer account not found."));

        if (officer.getRole() != Role.OFFICER) {
            throw new IllegalArgumentException("Only Department Officer accounts can be toggled here.");
        }

        officer.setEnabled(!officer.isEnabled());
        return userRepository.save(officer);
    }
}
