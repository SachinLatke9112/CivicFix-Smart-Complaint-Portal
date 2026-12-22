package com.civicfix.repository;

import com.civicfix.entity.Complaint;
import com.civicfix.entity.ComplaintHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface ComplaintHistoryRepository extends JpaRepository<ComplaintHistory, Long> {

    List<ComplaintHistory> findByComplaintOrderByChangedAtAsc(Complaint complaint);

    /**
     * Fetches complaint history along with the user who made each change
     * so Thymeleaf can display names with open-in-view=false.
     */
    @Query("""
            SELECT h FROM ComplaintHistory h
            JOIN FETCH h.changedBy
            WHERE h.complaint = :complaint
            ORDER BY h.changedAt ASC
            """)
    List<ComplaintHistory> findByComplaintWithUser(@Param("complaint") Complaint complaint);
}
