package com.civicfix.repository;

import com.civicfix.entity.User;
import com.civicfix.entity.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    boolean existsByEmail(String email);

    long countByRole(Role role);

    @Query("""
            SELECT u FROM User u
            LEFT JOIN FETCH u.department
            WHERE u.email = :email
            """)
    Optional<User> findByEmailWithDepartment(@Param("email") String email);

    @Query("""
            SELECT u FROM User u
            LEFT JOIN FETCH u.department
            WHERE u.role = :role
            ORDER BY u.fullName ASC
            """)
    List<User> findByRoleWithDepartment(@Param("role") Role role);
}
