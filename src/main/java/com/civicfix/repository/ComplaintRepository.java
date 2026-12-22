package com.civicfix.repository;

import com.civicfix.entity.Complaint;
import com.civicfix.entity.Department;
import com.civicfix.entity.User;
import com.civicfix.entity.enums.ComplaintPriority;
import com.civicfix.entity.enums.ComplaintStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface ComplaintRepository extends JpaRepository<Complaint, Long> {

    Optional<Complaint> findByTrackingCode(String trackingCode);

    Optional<Complaint> findByIdAndCitizen(Long id, User citizen);

    List<Complaint> findByCitizenOrderByCreatedAtDesc(User citizen);

    List<Complaint> findByCitizenAndStatusOrderByCreatedAtDesc(User citizen, ComplaintStatus status);

    List<Complaint> findAllByOrderByCreatedAtDesc();

    List<Complaint> findByDepartmentOrderByCreatedAtDesc(Department department);

    List<Complaint> findTop5ByOrderByCreatedAtDesc();

    long countByCitizen(User citizen);

    long countByCitizenAndStatus(User citizen, ComplaintStatus status);

    long countByStatus(ComplaintStatus status);

    /**
     * Fetches a citizen's complaints with department pre-loaded (prevents LazyInitializationException).
     * Supports optional status filter and keyword search on tracking code or title.
     */
    @Query("""
            SELECT c FROM Complaint c
            LEFT JOIN FETCH c.department
            WHERE c.citizen = :citizen
              AND (:status IS NULL OR c.status = :status)
              AND (:keyword IS NULL
                   OR LOWER(c.trackingCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(c.title) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY c.createdAt DESC
            """)
    List<Complaint> findCitizenComplaints(
            @Param("citizen") User citizen,
            @Param("status") ComplaintStatus status,
            @Param("keyword") String keyword
    );

    /**
     * Loads a single complaint only if it belongs to the given citizen (ownership protection).
     */
    @Query("""
            SELECT c FROM Complaint c
            JOIN FETCH c.citizen
            LEFT JOIN FETCH c.department
            WHERE c.id = :id AND c.citizen = :citizen
            """)
    Optional<Complaint> findDetailByIdAndCitizen(@Param("id") Long id, @Param("citizen") User citizen);

    /**
     * Loads all complaints with citizen and department eagerly fetched for the Admin portal.
     */
    @Query("""
            SELECT c FROM Complaint c
            JOIN FETCH c.citizen
            LEFT JOIN FETCH c.department
            ORDER BY c.createdAt DESC
            """)
    List<Complaint> findAllWithDetails();

    /**
     * Flexible Admin search supporting status, priority, department, and keyword filters.
     */
    @Query("""
            SELECT c FROM Complaint c
            JOIN FETCH c.citizen u
            LEFT JOIN FETCH c.department d
            WHERE (:status IS NULL OR c.status = :status)
              AND (:priority IS NULL OR c.priority = :priority)
              AND (:departmentId IS NULL OR d.id = :departmentId)
              AND (:keyword IS NULL
                   OR LOWER(c.trackingCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(c.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(c.location) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(u.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY c.createdAt DESC
            """)
    List<Complaint> findAdminComplaints(
            @Param("status") ComplaintStatus status,
            @Param("priority") ComplaintPriority priority,
            @Param("departmentId") Long departmentId,
            @Param("keyword") String keyword
    );

    /**
     * Loads any single complaint with citizen and department eagerly fetched for Admin review.
     */
    @Query("""
            SELECT c FROM Complaint c
            JOIN FETCH c.citizen
            LEFT JOIN FETCH c.department
            WHERE c.id = :id
            """)
    Optional<Complaint> findDetailById(@Param("id") Long id);

    /**
     * Loads complaints matching optional date range and department filters for reports and CSV export.
     */
    @Query("""
            SELECT c FROM Complaint c
            JOIN FETCH c.citizen
            LEFT JOIN FETCH c.department d
            WHERE (:startDate IS NULL OR c.createdAt >= :startDate)
              AND (:endDate IS NULL OR c.createdAt <= :endDate)
              AND (:departmentId IS NULL OR d.id = :departmentId)
            ORDER BY c.createdAt DESC
            """)
    List<Complaint> findForReport(
            @Param("startDate") LocalDateTime startDate,
            @Param("endDate") LocalDateTime endDate,
            @Param("departmentId") Long departmentId
    );

    long countByDepartment(Department department);

    long countByDepartmentAndStatus(Department department, ComplaintStatus status);

    /**
     * Fetches complaints assigned ONLY to the given department (for Department Officer portal).
     */
    @Query("""
            SELECT c FROM Complaint c
            JOIN FETCH c.citizen
            JOIN FETCH c.department
            WHERE c.department = :department
              AND (:status IS NULL OR c.status = :status)
              AND (:keyword IS NULL
                   OR LOWER(c.trackingCode) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(c.title) LIKE LOWER(CONCAT('%', :keyword, '%'))
                   OR LOWER(c.location) LIKE LOWER(CONCAT('%', :keyword, '%')))
            ORDER BY c.createdAt DESC
            """)
    List<Complaint> findOfficerComplaints(
            @Param("department") Department department,
            @Param("status") ComplaintStatus status,
            @Param("keyword") String keyword
    );

    /**
     * Loads a complaint only if it belongs to the officer's department (strict isolation).
     */
    @Query("""
            SELECT c FROM Complaint c
            JOIN FETCH c.citizen
            JOIN FETCH c.department
            WHERE c.id = :id AND c.department = :department
            """)
    Optional<Complaint> findDetailByIdAndDepartment(
            @Param("id") Long id,
            @Param("department") Department department
    );
}
