package com.civicfix.config;

import com.civicfix.entity.Department;
import com.civicfix.entity.User;
import com.civicfix.entity.enums.Role;
import com.civicfix.repository.DepartmentRepository;
import com.civicfix.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import java.util.List;

/**
 * Seeds one default Administrator account and starter municipal departments
 * on startup—only if they do not already exist in MySQL.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${civicfix.admin.name}")
    private String adminName;

    @Value("${civicfix.admin.email}")
    private String adminEmail;

    @Value("${civicfix.admin.password}")
    private String adminPassword;

    public DataInitializer(UserRepository userRepository,
                           DepartmentRepository departmentRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedAdminUser();
        seedDepartments();
    }

    private void seedAdminUser() {
        String normalizedEmail = adminEmail.trim().toLowerCase();
        if (!userRepository.existsByEmail(normalizedEmail)) {
            User admin = new User(
                    adminName,
                    normalizedEmail,
                    passwordEncoder.encode(adminPassword),
                    null,
                    Role.ADMIN
            );
            userRepository.save(admin);
            log.info("Seeded default ADMIN account: {} (remember to change the default password before deployment)", normalizedEmail);
        }
    }

    private void seedDepartments() {
        if (departmentRepository.count() == 0) {
            List<Department> defaults = List.of(
                    new Department("Roads & Infrastructure", "Potholes, footpaths, road resurfacing, and traffic signage.", "roads@civicfix.local"),
                    new Department("Water Supply", "Pipe leaks, low water pressure, and contaminated supply.", "water@civicfix.local"),
                    new Department("Electricity & Streetlights", "Non-working streetlights, exposed wires, and pole repairs.", "lights@civicfix.local"),
                    new Department("Sanitation & Solid Waste", "Garbage collection delays, illegal dumping, and street cleaning.", "sanitation@civicfix.local"),
                    new Department("Drainage & Sewerage", "Blocked drains, waterlogging, and manhole repairs.", "drainage@civicfix.local"),
                    new Department("Parks & Recreation", "Public park maintenance, broken benches, and fallen trees.", "parks@civicfix.local")
            );
            departmentRepository.saveAll(defaults);
            log.info("Seeded {} starter municipal departments.", defaults.size());
        }
    }
}
